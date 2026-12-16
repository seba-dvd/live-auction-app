package ro.unitbv.liveauction.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;

import org.springframework.data.domain.Persistable;

/**
 * One row per settled auction ({@code wallet_settlements}): makes POST /internal/wallet/settlements idempotent.
 * The primary key is the auction id, assigned by auction-service. {@link Persistable} makes {@code save()} insert
 * (and fail on a duplicate key) instead of silently merging into an existing row.
 */
@Entity
@Table(name = "wallet_settlements")
public class WalletSettlement implements Persistable<Long> {

    @Id
    @Column(name = "auction_id")
    private Long auctionId;

    @Column(name = "winner_username", length = 50)
    private String winnerUsername;    // null when the auction ended without bids

    @Column(name = "seller_username", nullable = false, length = 50)
    private String sellerUsername;

    @Column(name = "amount")
    private Long amount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Transient
    private boolean isNew = true;

    protected WalletSettlement() { }  // required by JPA

    public WalletSettlement(long auctionId, String winnerUsername, String sellerUsername, Long amount,
            Instant createdAt) {
        this.auctionId = auctionId;
        this.winnerUsername = winnerUsername;
        this.sellerUsername = sellerUsername;
        this.amount = amount;
        this.createdAt = createdAt;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.isNew = false;
    }

    @Override
    public Long getId() {
        return auctionId;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }

    public String getWinnerUsername() {
        return winnerUsername;
    }

    public String getSellerUsername() {
        return sellerUsername;
    }

    public Long getAmount() {
        return amount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
