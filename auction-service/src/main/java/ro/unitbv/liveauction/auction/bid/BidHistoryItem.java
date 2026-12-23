package ro.unitbv.liveauction.auction.bid;

import java.time.Instant;

/** One row of GET /api/bids/auction/{auctionId} (docs/api-contracts.md §7.2). */
public record BidHistoryItem(Long bidId, long amount, String bidderUsername, Instant createdAt) {

    static BidHistoryItem of(Bid bid) {
        return new BidHistoryItem(bid.getId(), bid.getAmount(), bid.getBidderUsername(), bid.getCreatedAt());
    }
}
