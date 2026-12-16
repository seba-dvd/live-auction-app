package ro.unitbv.liveauction.user.dto;

import ro.unitbv.liveauction.user.entity.Wallet;

/** docs/api-contracts.md §5.6: {@code available = balance - reserved}. */
public record WalletDto(long balance, long reserved, long available) {

    public static WalletDto of(Wallet wallet) {
        return new WalletDto(wallet.getBalance(), wallet.getReserved(), wallet.getAvailable());
    }
}
