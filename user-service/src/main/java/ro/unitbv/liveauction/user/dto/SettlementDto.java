package ro.unitbv.liveauction.user.dto;

/** Answer of POST /internal/wallet/settlements. */
public record SettlementDto(long auctionId, boolean alreadySettled) {
}
