package ro.unitbv.liveauction.auction.auction;

/** The lifecycle of an auction: SCHEDULED -> ACTIVE -> ENDED (docs/uml/state-auction.puml). */
public enum AuctionStatus {
    SCHEDULED,
    ACTIVE,
    ENDED
}
