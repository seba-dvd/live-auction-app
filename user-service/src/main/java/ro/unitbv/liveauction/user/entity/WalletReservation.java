package ro.unitbv.liveauction.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * The coins a user holds for one auction ({@code wallet_reservations}, unique per wallet and auction).
 * The sum of a wallet's reservations equals {@link Wallet#getReserved()}; {@code ReservationService} keeps both in
 * step while the wallet row is locked.
 */
@Entity
@Table(name = "wallet_reservations")
public class WalletReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    @Column(name = "auction_id", nullable = false)
    private long auctionId;           // logical reference to auction_db.auctions.id

    @Column(nullable = false)
    private long amount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected WalletReservation() { } // required by JPA

    public WalletReservation(Wallet wallet, long auctionId, long amount, Instant now) {
        requirePositive(amount);
        this.wallet = wallet;
        this.auctionId = auctionId;
        this.amount = amount;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Sets (does not add) the reserved amount, as PUT /internal/wallet/reservations requires. */
    public void changeAmount(long amount, Instant now) {
        requirePositive(amount);
        this.amount = amount;
        this.updatedAt = now;
    }

    private static void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }

    public Long getId() {
        return id;
    }

    public Wallet getWallet() {
        return wallet;
    }

    public long getAuctionId() {
        return auctionId;
    }

    public long getAmount() {
        return amount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
