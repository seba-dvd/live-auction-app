package ro.unitbv.liveauction.auction;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;

import ro.unitbv.liveauction.auction.auction.Auction;
import ro.unitbv.liveauction.auction.auction.AuctionPhoto;
import ro.unitbv.liveauction.auction.auction.AuctionRepository;
import ro.unitbv.liveauction.auction.auction.AuctionStatus;
import ro.unitbv.liveauction.auction.auction.SettlementStatus;

/**
 * K-S3-01: {@link Auction} on MySQL 8.4 with the Flyway schema (CHECK constraints included) and the row lock of
 * {@code findByIdForUpdate}. Skipped automatically when Docker is not available (CI always has Docker).
 */
@SpringBootTest
@TestPropertySource(properties = "app.scheduling.enabled=false")
@Import(TestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class AuctionRepositoryMySqlTests {

    private static final Instant START = Instant.parse("2026-12-10T18:00:00Z");
    private static final Instant END = Instant.parse("2026-12-10T19:00:00.123456Z");
    private static final Duration THIRTY_SECONDS = Duration.ofSeconds(30);

    @Autowired AuctionRepository auctions;
    @Autowired TransactionTemplate tx;

    @Test
    void savesEveryStateOfAnAuctionWithItsPhotos() {
        Auction created = newAuction(START.minusSeconds(60));
        created.addPhoto("main.jpg");
        created.addPhoto("second.png");
        Long id = auctions.save(created).getId();

        change(id, Auction::start);
        change(id, auction -> auction.acceptBid("ana.pop", 150, END.minusSeconds(10), THIRTY_SECONDS, THIRTY_SECONDS));
        change(id, Auction::end);
        change(id, Auction::markSettled);

        tx.executeWithoutResult(status -> {
            Auction auction = auctions.findById(id).orElseThrow();
            assertThat(auction.getStatus()).isEqualTo(AuctionStatus.ENDED);
            assertThat(auction.getSettlementStatus()).isEqualTo(SettlementStatus.DONE);
            assertThat(auction.getWinnerUsername()).isEqualTo("ana.pop");
            assertThat(auction.getFinalPrice()).isEqualTo(150);
            assertThat(auction.getStartTime()).isEqualTo(START);
            assertThat(auction.getOriginalEndTime()).isEqualTo(END);
            assertThat(auction.getEndTime()).isEqualTo(END.plusSeconds(30));
            assertThat(auction.getPhotos()).extracting(AuctionPhoto::getFilename)
                    .containsExactly("main.jpg", "second.png");
        });
    }

    @Test
    void findByIdForUpdateLosesNoBidUnderConcurrency() throws Exception {
        int threads = 10;
        Long id = auctions.save(newAuction(START)).getId();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                String bidder = "bidder" + i;
                futures.add(pool.submit(() -> {
                    start.await();
                    change(id, auction -> auction.acceptBid(bidder, auction.minimumNextBid(), START, THIRTY_SECONDS,
                            THIRTY_SECONDS));
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get(60, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        Auction auction = auctions.findById(id).orElseThrow();
        assertThat(auction.getBidCount()).isEqualTo(threads);
        assertThat(auction.getCurrentPrice()).isEqualTo(100 + (threads - 1) * 10);
    }

    private void change(Long id, Consumer<Auction> change) {
        tx.executeWithoutResult(status -> change.accept(auctions.findByIdForUpdate(id).orElseThrow()));
    }

    private static Auction newAuction(Instant now) {
        return new Auction("ion.vanzatorul", "Aparat foto", "Funcțional", 100, 10, START, END, now);
    }
}
