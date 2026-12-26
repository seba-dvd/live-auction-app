/**
 * Module {@code auction} (owner K): auctions, photos and their lifecycle.
 * <ul>
 *   <li>entities {@code Auction}, {@code AuctionPhoto} + enums {@code AuctionStatus}, {@code SettlementStatus}
 *       (tables {@code auctions}, {@code auction_photos} of V1__init.sql);</li>
 *   <li>{@code AuctionRepository}, including {@code findByIdForUpdate} ({@code @Lock(PESSIMISTIC_WRITE)}), which the
 *       {@code bid} module also uses;</li>
 *   <li>{@code AuctionController} ({@code /api/auctions/**}), {@code AuctionService}, {@code PhotoService}, DTO records;</li>
 *   <li>{@code AuctionLifecycleJob} ({@code @Scheduled(fixedDelay = 1000)}): SCHEDULED -> ACTIVE -> ENDED, then
 *       settlement through {@code WalletClient} with retry while PENDING;</li>
 *   <li>events {@code AuctionStartedEvent}, {@code AuctionEndedEvent}, published in the transaction and sent by the
 *       {@code live} module after commit.</li>
 * </ul>
 * TODO(K): the public list and details, photos and lifecycle job (K-S3-04 to K-S3-06), according to docs/team/K.md,
 * docs/api-contracts.md §6 and docs/uml/class-auction-service.puml.
 */
package ro.unitbv.liveauction.auction.auction;
