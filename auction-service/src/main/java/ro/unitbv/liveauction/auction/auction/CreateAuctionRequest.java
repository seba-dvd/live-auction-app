package ro.unitbv.liveauction.auction.auction;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Body of POST /api/auctions (docs/api-contracts.md §6.1). The rules that relate the two times to each other and to
 * "now" are checked by {@link AuctionService}, which answers with {@code INVALID_AUCTION_TIMES}.
 */
public record CreateAuctionRequest(
        @NotBlank @Size(min = 3, max = 120) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotNull @Min(1) Long startingPrice,
        @NotNull @Min(1) Long minIncrement,
        @NotNull Instant startTime,
        @NotNull Instant endTime) {
}
