package ro.unitbv.liveauction.auction.auction;

import java.time.Instant;
import java.util.List;

/**
 * One auction with everything about it (docs/api-contracts.md §6.5). {@code serverTime} lets the front-end correct the
 * difference between its clock and the server's.
 */
public record AuctionDetails(Long id, String title, String mainPhotoUrl, long currentPrice, int bidCount,
        AuctionStatus status, Instant startTime, Instant endTime, String description, List<String> photoUrls,
        String sellerUsername, long startingPrice, long minIncrement, String highestBidderUsername, int extensionCount,
        String winnerUsername, Long finalPrice, Instant serverTime) {

    static AuctionDetails of(Auction auction, Instant serverTime) {
        List<String> photoUrls = auction.getPhotos().stream().map(PhotoUrls::of).toList();
        return new AuctionDetails(auction.getId(), auction.getTitle(),
                photoUrls.isEmpty() ? null : photoUrls.getFirst(), auction.getCurrentPrice(), auction.getBidCount(),
                auction.getStatus(), auction.getStartTime(), auction.getEndTime(), auction.getDescription(),
                photoUrls, auction.getSellerUsername(), auction.getStartingPrice(), auction.getMinIncrement(),
                auction.getHighestBidderUsername(), auction.getExtensionCount(), auction.getWinnerUsername(),
                auction.getFinalPrice(), serverTime);
    }
}
