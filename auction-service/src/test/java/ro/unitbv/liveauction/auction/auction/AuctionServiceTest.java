package ro.unitbv.liveauction.auction.auction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ro.unitbv.liveauction.auction.exception.ApiException;

/** The time rules and the initial status of {@link AuctionService#create}, with a fixed clock. */
class AuctionServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-10T18:00:00Z");

    private final AuctionRepository repository = mock(AuctionRepository.class);
    private final AuctionService service = new AuctionService(repository, Clock.fixed(NOW, ZoneOffset.UTC));

    /** Offsets from "now" in seconds: the exact limits of docs/api-contracts.md §6.1. */
    @ParameterizedTest
    @CsvSource({
            "0,    60,     ACTIVE",
            "-60,  600,    ACTIVE",
            "1,    61,     SCHEDULED",
            "3600, 608400, SCHEDULED"
    })
    void acceptsTheLimitsAndChoosesTheStatus(long start, long end, AuctionStatus expected) {
        when(repository.save(any(Auction.class))).thenAnswer(call -> call.getArgument(0));

        AuctionDetails created = create(NOW.plusSeconds(start), NOW.plusSeconds(end));

        assertThat(created.status()).isEqualTo(expected);
        assertThat(created.sellerUsername()).isEqualTo("ion.vanzatorul");
        assertThat(created.currentPrice()).isEqualTo(100);
        assertThat(created.bidCount()).isZero();
        assertThat(created.serverTime()).isEqualTo(NOW);
    }

    @ParameterizedTest
    @CsvSource({
            "-61,  600",      // starts too far in the past
            "600,  600",      // ends when it starts
            "600,  300",      // ends before it starts
            "0,    59",       // shorter than 1 minute
            "0,    604801"    // longer than 7 days
    })
    void rejectsInvalidTimes(long start, long end) {
        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> create(NOW.plusSeconds(start), NOW.plusSeconds(end)))
                .satisfies(ex -> assertThat(ex.getCode()).isEqualTo("INVALID_AUCTION_TIMES"));
        verify(repository, never()).save(any());
    }

    @Test
    void nanosecondsAreDroppedAsTheDatabaseWould() {
        when(repository.save(any(Auction.class))).thenAnswer(call -> call.getArgument(0));

        AuctionDetails created = create(NOW.plusNanos(1_999), NOW.plus(Duration.ofHours(1)).plusNanos(999));

        assertThat(created.startTime()).isEqualTo(NOW.plusNanos(1_000));
        assertThat(created.endTime()).isEqualTo(NOW.plus(Duration.ofHours(1)));
    }

    private AuctionDetails create(Instant start, Instant end) {
        return service.create("ion.vanzatorul",
                new CreateAuctionRequest("Aparat foto", "Funcțional", 100L, 10L, start, end));
    }
}
