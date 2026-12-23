package ro.unitbv.liveauction.auction.client;

/** Answer of POST /internal/wallet/settlements; {@code alreadySettled} is true for a repeated request. */
public record SettlementResult(long auctionId, boolean alreadySettled) {
}
