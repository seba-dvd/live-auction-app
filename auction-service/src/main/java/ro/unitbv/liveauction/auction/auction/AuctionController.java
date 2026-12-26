package ro.unitbv.liveauction.auction.auction;

import jakarta.validation.Valid;
import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** {@code /api/auctions/**} (docs/api-contracts.md §6). */
@RestController
@RequestMapping("/api/auctions")
public class AuctionController {

    /** The caller's username, set only by the api-gateway (docs/api-contracts.md §2.4). */
    static final String USER_NAME = "X-User-Name";

    private final AuctionService auctionService;

    public AuctionController(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    @PostMapping
    public ResponseEntity<AuctionDetails> create(@RequestHeader(USER_NAME) String seller,
            @Valid @RequestBody CreateAuctionRequest request) {
        AuctionDetails created = auctionService.create(seller, request);
        return ResponseEntity.created(URI.create("/api/auctions/" + created.id())).body(created);
    }

    @GetMapping("/mine")
    public PagedModel<AuctionSummary> mine(@RequestHeader(USER_NAME) String seller,
            @PageableDefault(size = 20) Pageable pageable) {
        return auctionService.mine(seller, pageable);
    }
}
