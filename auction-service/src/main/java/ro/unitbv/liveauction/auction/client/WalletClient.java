package ro.unitbv.liveauction.auction.client;

/**
 * The wallet of user-service (docs/api-contracts.md §8.1), the only dependency on another service.
 * <p>
 * Every operation is idempotent. All of them throw {@link WalletException}: {@code INSUFFICIENT_FUNDS} (409) when the
 * wallet refuses the amount, {@code SERVICE_UNAVAILABLE} (503) when user-service does not answer.
 */
public interface WalletClient {

    /** Sets (does not add) the user's reservation for this auction to {@code amount}. */
    void reserve(String username, long auctionId, long amount);

    /** Releases the user's reservation for this auction; does nothing when there is none. */
    void release(String username, long auctionId);

    /** Settles an ended auction, once per {@code auctionId}. */
    SettlementResult settle(SettlementRequest request);
}
