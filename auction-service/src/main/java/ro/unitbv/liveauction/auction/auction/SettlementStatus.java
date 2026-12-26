package ro.unitbv.liveauction.auction.auction;

/** Whether user-service has settled an auction: NONE until it ends, PENDING until the settlement succeeds, then DONE. */
public enum SettlementStatus {
    NONE,
    PENDING,
    DONE
}
