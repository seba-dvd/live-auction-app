package ro.unitbv.liveauction.auction.bid;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only lists of bids (docs/api-contracts.md §7.2–7.3). */
@Service
public class BidQueryService {

    /** The maximum page size of docs/api-contracts.md §4. */
    static final int MAX_PAGE_SIZE = 50;

    /** Newest first; the id breaks ties between bids written in the same microsecond. */
    static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final BidRepository bidRepository;

    public BidQueryService(BidRepository bidRepository) {
        this.bidRepository = bidRepository;
    }

    @Transactional(readOnly = true)
    public PagedModel<BidHistoryItem> history(long auctionId, Pageable pageable) {
        return new PagedModel<>(bidRepository.findByAuctionId(auctionId, newestFirst(pageable))
                .map(BidHistoryItem::of));
    }

    @Transactional(readOnly = true)
    public PagedModel<MyBidItem> mine(String bidderUsername, Pageable pageable) {
        return new PagedModel<>(bidRepository.findByBidderUsername(bidderUsername, newestFirst(pageable))
                .map(MyBidItem::of));
    }

    /** The order is always newest first; a {@code sort} sent by the client is ignored. */
    private static Pageable newestFirst(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE),
                NEWEST_FIRST);
    }
}
