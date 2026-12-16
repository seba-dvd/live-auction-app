package ro.unitbv.liveauction.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * One movement of coins ({@code wallet_transactions}). Rows are only inserted, never changed.
 * {@code amount} is always positive; {@link TransactionType} gives the direction.
 */
@Entity
@Table(name = "wallet_transactions")
public class WalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)   // VARCHAR(20) in MySQL, not ENUM (Hibernate 7 default)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Column(nullable = false)
    private long amount;

    @Column(name = "auction_id")
    private Long auctionId;           // set for PAYMENT and PAYOUT

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected WalletTransaction() { } // required by JPA

    public WalletTransaction(Wallet wallet, TransactionType type, long amount, Long auctionId, Instant createdAt) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        this.wallet = wallet;
        this.type = type;
        this.amount = amount;
        this.auctionId = auctionId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Wallet getWallet() {
        return wallet;
    }

    public TransactionType getType() {
        return type;
    }

    public long getAmount() {
        return amount;
    }

    public Long getAuctionId() {
        return auctionId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
