package ro.unitbv.liveauction.user.dto;

import java.time.Instant;

import ro.unitbv.liveauction.user.entity.TransactionType;
import ro.unitbv.liveauction.user.entity.WalletTransaction;

/** One row of GET /api/wallet/transactions (docs/api-contracts.md §5.7). */
public record WalletTransactionDto(Long id, TransactionType type, long amount, Long auctionId, Instant createdAt) {

    public static WalletTransactionDto of(WalletTransaction transaction) {
        return new WalletTransactionDto(transaction.getId(), transaction.getType(), transaction.getAmount(),
                transaction.getAuctionId(), transaction.getCreatedAt());
    }
}
