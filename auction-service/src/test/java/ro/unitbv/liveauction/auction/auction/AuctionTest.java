package ro.unitbv.liveauction.auction.auction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

/** The state changes of {@link Auction}, with fixed times and without Spring. */
class AuctionTest {

    private static final Instant START = Instant.parse("2026-12-10T18:00:00Z");
    private static final Instant END = Instant.parse("2026-12-10T19:00:00Z");
    private static final Duration THIRTY_SECONDS = Duration.ofSeconds(30);

    @Test
    void newAuctionIsScheduledUntilItsStartTime() {
        Auction auction = createdAt(START.minusSeconds(1));

        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.SCHEDULED);
        assertThat(auction.getCurrentPrice()).isEqualTo(100);
        assertThat(auction.getBidCount()).isZero();
        assertThat(auction.getHighestBidderUsername()).isNull();
        assertThat(auction.getOriginalEndTime()).isEqualTo(END);
        assertThat(auction.getSettlementStatus()).isEqualTo(SettlementStatus.NONE);
    }

    @Test
    void newAuctionIsActiveWhenItsStartTimeIsNow() {
        assertThat(createdAt(START).getStatus()).isEqualTo(AuctionStatus.ACTIVE);
    }

    @Test
    void invalidPricesAndTimesAreRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> auction(0, 10, END));
        assertThatIllegalArgumentException().isThrownBy(() -> auction(100, 0, END));
        assertThatIllegalArgumentException().isThrownBy(() -> auction(100, 10, START));
    }

    @Test
    void startIsAllowedOnlyOnce() {
        Auction auction = createdAt(START.minusSeconds(1));

        auction.start();

        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.ACTIVE);
        assertThatIllegalStateException().isThrownBy(auction::start);
    }

    @Test
    void firstBidMayEqualTheStartingPriceAndTheNextNeedsTheIncrement() {
        Auction auction = createdAt(START);
        assertThat(auction.minimumNextBid()).isEqualTo(100);

        assertThat(bid(auction, "ana.pop", 100, START)).isFalse();

        assertThat(auction.getCurrentPrice()).isEqualTo(100);
        assertThat(auction.getHighestBidderUsername()).isEqualTo("ana.pop");
        assertThat(auction.getBidCount()).isEqualTo(1);
        assertThat(auction.minimumNextBid()).isEqualTo(110);
        assertThatIllegalArgumentException().isThrownBy(() -> bid(auction, "dan.ionescu", 109, START));
        assertThat(auction.getHighestBidderUsername()).isEqualTo("ana.pop");
    }

    @Test
    void bidWithLessThanTheWindowLeftExtendsTheAuction() {
        Auction auction = createdAt(START);

        assertThat(bid(auction, "ana.pop", 100, END.minusSeconds(30))).isFalse();   // exactly 30 s left
        assertThat(auction.getEndTime()).isEqualTo(END);

        assertThat(bid(auction, "dan.ionescu", 110, END.minusMillis(29_999))).isTrue();
        assertThat(auction.getEndTime()).isEqualTo(END.plusSeconds(30));
        assertThat(auction.getOriginalEndTime()).isEqualTo(END);
        assertThat(auction.getExtensionCount()).isEqualTo(1);
    }

    @Test
    void bidsAreRefusedOutsideTheActivePeriod() {
        assertThatIllegalStateException()
                .isThrownBy(() -> bid(createdAt(START.minusSeconds(1)), "ana.pop", 100, START));
        assertThatIllegalStateException().isThrownBy(() -> bid(createdAt(START), "ana.pop", 100, END));
    }

    @Test
    void endWithBidsSetsTheWinnerAndTheFinalPrice() {
        Auction auction = createdAt(START);
        bid(auction, "ana.pop", 170, START);

        auction.end();

        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.ENDED);
        assertThat(auction.getWinnerUsername()).isEqualTo("ana.pop");
        assertThat(auction.getFinalPrice()).isEqualTo(170);
        assertThat(auction.getSettlementStatus()).isEqualTo(SettlementStatus.PENDING);
        assertThatIllegalStateException().isThrownBy(auction::end);
    }

    @Test
    void endWithoutBidsHasNoWinner() {
        Auction auction = createdAt(START);

        auction.end();

        assertThat(auction.getWinnerUsername()).isNull();
        assertThat(auction.getFinalPrice()).isNull();
        assertThat(auction.getSettlementStatus()).isEqualTo(SettlementStatus.PENDING);
    }

    @Test
    void onlyAPendingSettlementCanBeMarkedAsDone() {
        Auction auction = createdAt(START);
        assertThatIllegalStateException().isThrownBy(auction::markSettled);
        auction.end();

        auction.markSettled();

        assertThat(auction.getSettlementStatus()).isEqualTo(SettlementStatus.DONE);
    }

    @Test
    void photosAreNumberedFromZeroAndLimitedToFive() {
        Auction auction = createdAt(START);
        for (int i = 0; i < Auction.MAX_PHOTOS; i++) {
            AuctionPhoto photo = auction.addPhoto(i + ".jpg");
            assertThat(photo.getPosition()).isEqualTo(i);
            assertThat(photo.isMain()).isEqualTo(i == 0);
        }

        assertThatIllegalStateException().isThrownBy(() -> auction.addPhoto("5.jpg"));
    }

    private static Auction createdAt(Instant now) {
        return new Auction("ion.vanzatorul", "Aparat foto", "Funcțional", 100, 10, START, END, now);
    }

    private static Auction auction(long startingPrice, long minIncrement, Instant endTime) {
        return new Auction("ion.vanzatorul", "Aparat foto", "Funcțional", startingPrice, minIncrement, START, endTime,
                START);
    }

    private static boolean bid(Auction auction, String bidder, long amount, Instant now) {
        return auction.acceptBid(bidder, amount, now, THIRTY_SECONDS, THIRTY_SECONDS);
    }
}
