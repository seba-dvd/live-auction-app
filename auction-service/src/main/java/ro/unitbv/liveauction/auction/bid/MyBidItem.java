package ro.unitbv.liveauction.auction.bid;

import java.time.Instant;

/** One row of GET /api/bids/mine (docs/api-contracts.md §7.3). */
public record MyBidItem(Long bidId, Long auctionId, long amount, Instant createdAt) {

    static MyBidItem of(Bid bid) {
        return new MyBidItem(bid.getId(), bid.getAuctionId(), bid.getAmount(), bid.getCreatedAt());
    }
}
