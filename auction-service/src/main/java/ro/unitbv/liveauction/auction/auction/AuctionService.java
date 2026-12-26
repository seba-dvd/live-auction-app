package ro.unitbv.liveauction.auction.auction;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ro.unitbv.liveauction.auction.exception.ApiException;
import ro.unitbv.liveauction.auction.exception.ErrorCode;

/** Creating and listing auctions (docs/api-contracts.md §6). */
@Service
public class AuctionService {

    /** A {@code startTime} this far in the past is still accepted, because of the client's clock. */
    static final Duration START_TOLERANCE = Duration.ofMinutes(1);
    static final Duration MIN_DURATION = Duration.ofMinutes(1);
    static final Duration MAX_DURATION = Duration.ofDays(7);
    /** The maximum page size of docs/api-contracts.md §4. */
    static final int MAX_PAGE_SIZE = 50;

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final AuctionRepository auctionRepository;
    private final Clock clock;

    public AuctionService(AuctionRepository auctionRepository, Clock clock) {
        this.auctionRepository = auctionRepository;
        this.clock = clock;
    }

    @Transactional
    public AuctionDetails create(String seller, CreateAuctionRequest request) {
        Instant now = now();
        // The columns are DATETIME(6): drop the nanoseconds here, so the response equals what is stored.
        Instant startTime = request.startTime().truncatedTo(ChronoUnit.MICROS);
        Instant endTime = request.endTime().truncatedTo(ChronoUnit.MICROS);
        checkTimes(startTime, endTime, now);
        Auction auction = auctionRepository.save(new Auction(seller, request.title(), request.description(),
                request.startingPrice(), request.minIncrement(), startTime, endTime, now));
        return AuctionDetails.of(auction, now);
    }

    /** The auctions of one seller, newest first unless the client asks for another order. */
    @Transactional(readOnly = true)
    public PagedModel<AuctionSummary> mine(String seller, Pageable pageable) {
        Pageable page = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), MAX_PAGE_SIZE),
                pageable.getSortOr(NEWEST_FIRST));
        return new PagedModel<>(auctionRepository.findBySellerUsername(seller, page).map(AuctionSummary::of));
    }

    private static void checkTimes(Instant startTime, Instant endTime, Instant now) {
        if (startTime.isBefore(now.minus(START_TOLERANCE))) {
            throw invalidTimes("Data de început nu poate fi în trecut.");
        }
        if (!endTime.isAfter(startTime)) {
            throw invalidTimes("Data de sfârșit trebuie să fie după data de început.");
        }
        Duration duration = Duration.between(startTime, endTime);
        if (duration.compareTo(MIN_DURATION) < 0 || duration.compareTo(MAX_DURATION) > 0) {
            throw invalidTimes("Durata licitației trebuie să fie între 1 minut și 7 zile.");
        }
    }

    private static ApiException invalidTimes(String detail) {
        return new ApiException(ErrorCode.INVALID_AUCTION_TIMES, detail);
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }
}
