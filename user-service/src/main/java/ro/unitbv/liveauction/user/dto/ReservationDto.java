package ro.unitbv.liveauction.user.dto;

import ro.unitbv.liveauction.user.entity.Wallet;

/** Answer of PUT /internal/wallet/reservations: the reservation and the wallet after it. */
public record ReservationDto(String username, long auctionId, long amount, long balance, long reserved,
        long available) {

    public static ReservationDto of(Wallet wallet, long auctionId, long amount) {
        return new ReservationDto(wallet.getUsername(), auctionId, amount, wallet.getBalance(),
                wallet.getReserved(), wallet.getAvailable());
    }
}
