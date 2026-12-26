package ro.unitbv.liveauction.auction.auction;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * An auction ({@code auctions}). There are no setters: every change goes through the methods below, which keep the
 * CHECK constraints of V1__init.sql true, and is made while the row is locked
 * ({@link AuctionRepository#findByIdForUpdate}).
 * <p>
 * The callers check the business rules first and answer with the error codes of docs/api-contracts.md. The exceptions
 * thrown here only guard the invariants, so they mean a bug in the caller.
 */
@Entity
@Table(name = "auctions")
public class Auction {

    public static final int MAX_PHOTOS = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "seller_username", nullable = false, length = 50)
    private String sellerUsername;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "starting_price", nullable = false)
    private long startingPrice;

    @Column(name = "min_increment", nullable = false)
    private long minIncrement;

    @Column(name = "current_price", nullable = false)
    private long currentPrice;             // = startingPrice until the first bid

    @Column(name = "highest_bidder_username", length = 50)
    private String highestBidderUsername;  // null if and only if bidCount = 0

    @Column(name = "bid_count", nullable = false)
    private int bidCount;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;               // moves forward with anti-sniping

    @Column(name = "original_end_time", nullable = false)
    private Instant originalEndTime;

    @Column(name = "extension_count", nullable = false)
    private int extensionCount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)        // VARCHAR(20) in MySQL, not ENUM (Hibernate 7 default)
    @Column(nullable = false, length = 20)
    private AuctionStatus status;

    @Column(name = "winner_username", length = 50)
    private String winnerUsername;         // null when the auction ended without bids

    @Column(name = "final_price")
    private Long finalPrice;               // null when the auction ended without bids

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "settlement_status", nullable = false, length = 20)
    private SettlementStatus settlementStatus;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "auction", cascade = CascadeType.ALL)
    @OrderBy("position")
    @BatchSize(size = 50)                  // the lists read the main photo of a whole page in one query
    private List<AuctionPhoto> photos = new ArrayList<>();

    protected Auction() { }                // required by JPA

    /** A new auction without bids: ACTIVE if {@code startTime} is not after {@code now}, otherwise SCHEDULED. */
    public Auction(String sellerUsername, String title, String description, long startingPrice, long minIncrement,
            Instant startTime, Instant endTime, Instant now) {
        if (startingPrice < 1 || minIncrement < 1) {
            throw new IllegalArgumentException("startingPrice and minIncrement must be at least 1");
        }
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("endTime must be after startTime");
        }
        this.sellerUsername = sellerUsername;
        this.title = title;
        this.description = description;
        this.startingPrice = startingPrice;
        this.minIncrement = minIncrement;
        this.currentPrice = startingPrice;
        this.startTime = startTime;
        this.endTime = endTime;
        this.originalEndTime = endTime;
        this.status = startTime.isAfter(now) ? AuctionStatus.SCHEDULED : AuctionStatus.ACTIVE;
        this.settlementStatus = SettlementStatus.NONE;
        this.createdAt = now;
    }

    /** The smallest amount the next bid may have (docs/api-contracts.md §7.1). */
    public long minimumNextBid() {
        return bidCount == 0 ? startingPrice : Math.addExact(currentPrice, minIncrement);
    }

    /**
     * Makes {@code bidder} the leader. Anti-sniping: with less than {@code window} left, {@code endTime} moves
     * forward by {@code extension} ({@code app.anti-sniping.*}).
     *
     * @return whether the auction was extended
     */
    public boolean acceptBid(String bidder, long amount, Instant now, Duration window, Duration extension) {
        requireStatus(AuctionStatus.ACTIVE);
        if (!now.isBefore(endTime)) {
            throw new IllegalStateException("the auction ended at " + endTime);
        }
        if (amount < minimumNextBid()) {
            throw new IllegalArgumentException("a bid of " + amount + " is below the minimum " + minimumNextBid());
        }
        currentPrice = amount;
        highestBidderUsername = bidder;
        bidCount++;
        boolean extended = Duration.between(now, endTime).compareTo(window) < 0;
        if (extended) {
            endTime = endTime.plus(extension);
            extensionCount++;
        }
        return extended;
    }

    /** SCHEDULED -> ACTIVE; the caller checks {@code startTime}. */
    public void start() {
        requireStatus(AuctionStatus.SCHEDULED);
        status = AuctionStatus.ACTIVE;
    }

    /**
     * ACTIVE -> ENDED: the leader, if any, wins at the current price and the settlement becomes PENDING.
     * The caller checks {@code endTime} again after taking the lock, because anti-sniping may have moved it.
     */
    public void end() {
        requireStatus(AuctionStatus.ACTIVE);
        status = AuctionStatus.ENDED;
        if (bidCount > 0) {
            winnerUsername = highestBidderUsername;
            finalPrice = currentPrice;
        }
        settlementStatus = SettlementStatus.PENDING;
    }

    /** PENDING -> DONE, after user-service confirmed the settlement. */
    public void markSettled() {
        if (settlementStatus != SettlementStatus.PENDING) {
            throw new IllegalStateException("settlement is " + settlementStatus + ", expected PENDING");
        }
        settlementStatus = SettlementStatus.DONE;
    }

    /** Adds a photo after the existing ones; the first one is the main photo. */
    public AuctionPhoto addPhoto(String filename) {
        if (photos.size() >= MAX_PHOTOS) {
            throw new IllegalStateException("an auction has at most " + MAX_PHOTOS + " photos");
        }
        AuctionPhoto photo = new AuctionPhoto(this, filename, photos.size());
        photos.add(photo);
        return photo;
    }

    private void requireStatus(AuctionStatus expected) {
        if (status != expected) {
            throw new IllegalStateException("auction is " + status + ", expected " + expected);
        }
    }

    public Long getId() {
        return id;
    }

    public String getSellerUsername() {
        return sellerUsername;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public long getStartingPrice() {
        return startingPrice;
    }

    public long getMinIncrement() {
        return minIncrement;
    }

    public long getCurrentPrice() {
        return currentPrice;
    }

    public String getHighestBidderUsername() {
        return highestBidderUsername;
    }

    public int getBidCount() {
        return bidCount;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public Instant getOriginalEndTime() {
        return originalEndTime;
    }

    public int getExtensionCount() {
        return extensionCount;
    }

    public AuctionStatus getStatus() {
        return status;
    }

    public String getWinnerUsername() {
        return winnerUsername;
    }

    public Long getFinalPrice() {
        return finalPrice;
    }

    public SettlementStatus getSettlementStatus() {
        return settlementStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<AuctionPhoto> getPhotos() {
        return Collections.unmodifiableList(photos);
    }
}
