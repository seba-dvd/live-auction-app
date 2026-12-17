package ro.unitbv.liveauction.user.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Body of POST /api/wallet/top-up (docs/api-contracts.md §5.8): a demo top-up between 1 and 10000 coins. */
public record TopUpRequest(@NotNull @Min(1) @Max(10_000) Long amount) {
}
