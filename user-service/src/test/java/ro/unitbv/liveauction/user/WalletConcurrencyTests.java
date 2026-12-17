package ro.unitbv.liveauction.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;

import ro.unitbv.liveauction.user.dto.RegisterRequest;
import ro.unitbv.liveauction.user.dto.ReservationRequest;
import ro.unitbv.liveauction.user.dto.SettlementDto;
import ro.unitbv.liveauction.user.dto.SettlementRequest;
import ro.unitbv.liveauction.user.exception.ApiException;
import ro.unitbv.liveauction.user.exception.ErrorCode;
import ro.unitbv.liveauction.user.service.AuthService;
import ro.unitbv.liveauction.user.service.ReservationService;
import ro.unitbv.liveauction.user.service.SettlementService;

/**
 * D-S4-02: the wallet invariant under real concurrency, on MySQL 8.4 with the Flyway schema (CHECK constraints and
 * foreign keys included). Skipped automatically when Docker is not available (CI always has Docker).
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class WalletConcurrencyTests {

    private static final int THREADS = 20;
    private static final long AMOUNT = 75;        // 20 x 75 = 1500 > 1000: only 13 reservations fit

    private static final AtomicInteger RUN = new AtomicInteger();

    @Autowired AuthService authService;
    @Autowired ReservationService reservationService;
    @Autowired SettlementService settlementService;
    @Autowired JdbcTemplate jdbc;

    @RepeatedTest(10)
    void parallelReservationsNeverExceedTheBalance() throws Exception {
        String username = register("conc" + RUN.incrementAndGet());
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger refused = new AtomicInteger();

        runInParallel(THREADS, index -> () -> {
            try {
                reservationService.reserve(new ReservationRequest(username, 1000L + index, AMOUNT));
                accepted.incrementAndGet();
            } catch (ApiException ex) {
                assertThat(ex.getCode()).isEqualTo(ErrorCode.INSUFFICIENT_FUNDS);
                refused.incrementAndGet();
            }
            return null;
        });

        long balance = jdbc.queryForObject("select balance from wallets where username = ?", Long.class, username);
        long reserved = jdbc.queryForObject("select reserved from wallets where username = ?", Long.class, username);
        long sumOfReservations = jdbc.queryForObject("""
                select coalesce(sum(r.amount), 0) from wallet_reservations r join wallets w on w.id = r.wallet_id
                where w.username = ?""", Long.class, username);

        assertThat(accepted.get()).isEqualTo(13);
        assertThat(refused.get()).isEqualTo(THREADS - 13);
        assertThat(balance).isEqualTo(1000);
        assertThat(reserved).isEqualTo(13 * AMOUNT).isLessThanOrEqualTo(balance);
        assertThat(sumOfReservations).isEqualTo(reserved);
    }

    @Test
    void concurrentSettlementsOfTheSameAuctionMoveTheMoneyOnce() throws Exception {
        String seller = register("conc.seller");
        String winner = register("conc.winner");
        String loser = register("conc.loser");
        long auctionId = 77_000;
        reservationService.reserve(new ReservationRequest(loser, auctionId, 150L));
        reservationService.reserve(new ReservationRequest(winner, auctionId, 200L));
        SettlementRequest request = new SettlementRequest(auctionId, winner, seller, 200L);
        AtomicInteger firstTime = new AtomicInteger();

        runInParallel(5, index -> () -> {
            SettlementDto dto = settlementService.settle(request);
            if (!dto.alreadySettled()) {
                firstTime.incrementAndGet();
            }
            return null;
        });

        assertThat(firstTime.get()).isEqualTo(1);
        assertThat(wallet(winner)).containsExactly(800L, 0L);
        assertThat(wallet(loser)).containsExactly(1000L, 0L);
        assertThat(wallet(seller)).containsExactly(1200L, 0L);
        assertThat(jdbc.queryForObject("select count(*) from wallet_transactions where auction_id = ?",
                Integer.class, auctionId)).isEqualTo(2);   // one PAYMENT + one PAYOUT
    }

    @Test
    void settlementsSharingWalletsInOppositeRolesDoNotDeadlock() throws Exception {
        String ana = register("conc.ana");
        String bob = register("conc.bob");
        reservationService.reserve(new ReservationRequest(ana, 88_001L, 100L));
        reservationService.reserve(new ReservationRequest(bob, 88_002L, 100L));

        // Ana buys from Bob while Bob buys from Ana: without a fixed lock order these two can deadlock.
        runInParallel(2, index -> () -> index == 0
                ? settlementService.settle(new SettlementRequest(88_001L, ana, bob, 100L))
                : settlementService.settle(new SettlementRequest(88_002L, bob, ana, 100L)));

        assertThat(wallet(ana)).containsExactly(1000L, 0L);
        assertThat(wallet(bob)).containsExactly(1000L, 0L);
    }

    private String register(String username) {
        authService.register(new RegisterRequest(username, username + "@example.com", "parola-sigura-123", "Test"));
        return username;
    }

    private List<Long> wallet(String username) {
        return jdbc.queryForObject("select balance, reserved from wallets where username = ?",
                (rs, row) -> List.of(rs.getLong(1), rs.getLong(2)), username);
    }

    /** Starts {@code count} tasks at the same moment and rethrows the first failure. */
    private static void runInParallel(int count, java.util.function.IntFunction<Callable<?>> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(count);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                Callable<?> work = task.apply(i);
                futures.add(pool.submit(() -> {
                    start.await();
                    return work.call();
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(60, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
