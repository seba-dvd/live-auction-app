package ro.unitbv.liveauction.auction.bid;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/bids/**} (docs/api-contracts.md §7). */
@RestController
@RequestMapping("/api/bids")
public class BidController {

    /** The caller's username, set only by the api-gateway (docs/api-contracts.md §2.4). */
    static final String USER_NAME = "X-User-Name";

    private final BidQueryService bidQueryService;

    public BidController(BidQueryService bidQueryService) {
        this.bidQueryService = bidQueryService;
    }

    /** Public: anyone can see the history of an auction. */
    @GetMapping("/auction/{auctionId}")
    public PagedModel<BidHistoryItem> history(@PathVariable long auctionId,
            @PageableDefault(size = 20) Pageable pageable) {
        return bidQueryService.history(auctionId, pageable);
    }

    @GetMapping("/mine")
    public PagedModel<MyBidItem> mine(@RequestHeader(USER_NAME) String username,
            @PageableDefault(size = 20) Pageable pageable) {
        return bidQueryService.mine(username, pageable);
    }
}
