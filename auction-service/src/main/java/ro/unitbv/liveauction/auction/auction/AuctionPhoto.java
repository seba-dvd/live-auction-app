package ro.unitbv.liveauction.auction.auction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One photo of an auction ({@code auction_photos}); created only through {@link Auction#addPhoto}. */
@Entity
@Table(name = "auction_photos")
public class AuctionPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auction_id", nullable = false)
    private Auction auction;

    @Column(nullable = false, unique = true, length = 64)
    private String filename;          // random UUID + extension, never the client's file name

    @Column(nullable = false)
    private int position;             // 0..4

    protected AuctionPhoto() { }      // required by JPA

    AuctionPhoto(Auction auction, String filename, int position) {
        this.auction = auction;
        this.filename = filename;
        this.position = position;
    }

    /** The main photo is the first one uploaded. */
    public boolean isMain() {
        return position == 0;
    }

    public Long getId() {
        return id;
    }

    public Auction getAuction() {
        return auction;
    }

    public String getFilename() {
        return filename;
    }

    public int getPosition() {
        return position;
    }
}
