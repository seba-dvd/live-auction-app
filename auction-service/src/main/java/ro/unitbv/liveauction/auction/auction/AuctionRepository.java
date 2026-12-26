package ro.unitbv.liveauction.auction.auction;

import jakarta.persistence.LockModeType;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    Page<Auction> findBySellerUsername(String sellerUsername, Pageable pageable);

    /**
     * {@code SELECT ... FOR UPDATE}: the row stays locked until the transaction ends, so the bids and the closing of
     * the same auction run one after the other (ADR-001). Call it inside a transaction, before any other read of the
     * same auction: an entity that is already loaded would keep its old values.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Auction a where a.id = :id")
    Optional<Auction> findByIdForUpdate(@Param("id") Long id);
}
