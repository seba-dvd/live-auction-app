/**
 * Module {@code client} (owners K and M): {@code WalletClient}, the only call to another service.
 * <ul>
 *   <li>{@code reserve(username, auctionId, amount)}: {@code PUT /internal/wallet/reservations} (bid module);</li>
 *   <li>{@code release(username, auctionId)}: {@code DELETE /internal/wallet/reservations} (bid module);</li>
 *   <li>{@code settle(auctionId, winnerUsername, sellerUsername, amount)}: {@code POST /internal/wallet/settlements}
 *       (auction module).</li>
 * </ul>
 * Two implementations: {@code HttpWalletClient} ({@code RestClient}, header {@code X-Internal-Key}, connect 2 s,
 * read 5 s) and {@code StubWalletClient} ({@code @Profile("stub")}, in memory).
 * <p>
 * TODO(K, M) S3: implement according to docs/team/K.md, docs/team/M.md and docs/api-contracts.md §8 (ADR-003).
 */
package ro.unitbv.liveauction.auction.client;
