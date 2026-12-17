package ro.unitbv.liveauction.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

/**
 * The coins of one user ({@code wallets}, 1:1 with {@code users} through {@code username}).
 * <p>
 * Invariant, also enforced by the CHECK in V1__init.sql: {@code 0 <= reserved <= balance}.
 * {@code available = balance - reserved} is computed, never stored. Every change goes through the methods below,
 * which keep the invariant, and is made while the row is locked ({@code WalletRepository#findByUsernameForUpdate}).
 */
@Entity
@Table(name = "wallets")
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false)
    private long balance;

    @Column(nullable = false)
    private long reserved;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Wallet() { }            // required by JPA

    public Wallet(String username, long balance, Instant now) {
        if (balance < 0) {
            throw new IllegalArgumentException("balance must not be negative");
        }
        this.username = username;
        this.balance = balance;
        this.reserved = 0;
        this.updatedAt = now;
    }

    public long getAvailable() {
        return balance - reserved;
    }

    /** Adds coins to the balance (sign-up bonus, top-up, payout). */
    public void credit(long amount, Instant now) {
        requirePositive(amount);
        balance = Math.addExact(balance, amount);
        updatedAt = now;
    }

    /** Takes coins from the available part of the balance (payment); the caller releases the reservation first. */
    public void debit(long amount, Instant now) {
        requirePositive(amount);
        if (amount > getAvailable()) {
            throw new IllegalStateException("debit of " + amount + " exceeds the available " + getAvailable());
        }
        balance -= amount;
        updatedAt = now;
    }

    /**
     * Changes the reserved coins by {@code delta} (positive to reserve, negative to release).
     * The caller checks the funds first; this method only guards the invariant.
     */
    public void changeReserved(long delta, Instant now) {
        long next = Math.addExact(reserved, delta);
        if (next < 0 || next > balance) {
            throw new IllegalStateException("reserved would become " + next + " for a balance of " + balance);
        }
        reserved = next;
        updatedAt = now;
    }

    private static void requirePositive(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public long getBalance() {
        return balance;
    }

    public long getReserved() {
        return reserved;
    }

    public long getVersion() {
        return version;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
