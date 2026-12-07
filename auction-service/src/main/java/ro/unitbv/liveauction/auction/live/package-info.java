/**
 * Module {@code live} (owner R): real-time messages over STOMP / WebSocket.
 * <ul>
 *   <li>{@link ro.unitbv.liveauction.auction.live.WebSocketConfig}: endpoint {@code /ws}, simple broker;</li>
 *   <li>{@code JwtChannelInterceptor}: validates the JWT of the CONNECT frame, Principal name = username;</li>
 *   <li>{@code LiveEventPublisher}: {@code @TransactionalEventListener(phase = AFTER_COMMIT)} methods that turn the
 *       events of the {@code auction} and {@code bid} modules into the envelope {@code {type, auctionId, serverTime, data}}
 *       and send it with {@code SimpMessagingTemplate} to {@code /topic/auctions/{id}} or
 *       {@code /user/queue/notifications}.</li>
 * </ul>
 * TODO(R): implement according to docs/team/R.md and docs/api-contracts.md §9.
 */
package ro.unitbv.liveauction.auction.live;
