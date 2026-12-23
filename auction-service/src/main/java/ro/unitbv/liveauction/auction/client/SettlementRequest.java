package ro.unitbv.liveauction.auction.client;

/**
 * Body of POST /internal/wallet/settlements. For an auction without bids, {@code winnerUsername} and {@code amount}
 * are both {@code null}.
 */
public record SettlementRequest(long auctionId, String winnerUsername, String sellerUsername, Long amount) {
}
