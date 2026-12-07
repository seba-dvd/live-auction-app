/**
 * Module {@code bid} (owner M): placing bids and the bid history.
 * <ul>
 *   <li>entity {@code Bid} (table {@code bids}, FK to {@code auctions}), {@code BidRepository};</li>
 *   <li>{@code BidController}: {@code POST /api/bids}, {@code GET /api/bids/auction/{auctionId}}, {@code GET /api/bids/mine};</li>
 *   <li>{@code BidService.placeBid(...)}: one {@code @Transactional} method that locks the auction row
 *       ({@code SELECT ... FOR UPDATE}), validates (409 AUCTION_NOT_ACTIVE, 403 OWN_AUCTION, 400 BID_TOO_LOW),
 *       reserves funds through {@code WalletClient}, updates the auction (anti-sniping: less than 30 s left ->
 *       endTime += 30 s), inserts the bid, releases the previous leader's reservation and publishes
 *       {@code BidPlacedEvent};</li>
 *   <li>the {@code live} module sends BID_PLACED and OUTBID only after commit.</li>
 * </ul>
 * TODO(M): implement according to docs/team/M.md, docs/api-contracts.md §7, ADR-001 and
 * docs/uml/sequence-place-bid.puml.
 */
package ro.unitbv.liveauction.auction.bid;
