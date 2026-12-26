package ro.unitbv.liveauction.auction.auction;

import java.time.Instant;

/** One row of the auction lists (docs/api-contracts.md §6.4). */
public record AuctionSummary(Long id, String title, String mainPhotoUrl, long currentPrice, int bidCount,
        AuctionStatus status, Instant startTime, Instant endTime) {

    static AuctionSummary of(Auction auction) {
        String mainPhotoUrl = auction.getPhotos().stream()
                .findFirst()
                .map(PhotoUrls::of)
                .orElse(null);
        return new AuctionSummary(auction.getId(), auction.getTitle(), mainPhotoUrl, auction.getCurrentPrice(),
                auction.getBidCount(), auction.getStatus(), auction.getStartTime(), auction.getEndTime());
    }
}
