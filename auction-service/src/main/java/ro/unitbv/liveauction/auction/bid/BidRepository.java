package ro.unitbv.liveauction.auction.bid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BidRepository extends JpaRepository<Bid, Long> {

    Page<Bid> findByAuctionId(Long auctionId, Pageable pageable);

    Page<Bid> findByBidderUsername(String bidderUsername, Pageable pageable);
}
