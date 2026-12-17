package ro.unitbv.liveauction.user.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/** Body of PUT /internal/wallet/reservations (docs/api-contracts.md §8.1). */
public record ReservationRequest(
        @NotNull @Pattern(regexp = Validation.USERNAME_REGEX, message = Validation.USERNAME_MESSAGE) String username,
        @NotNull @Positive Long auctionId,
        @NotNull @Positive Long amount) {
}
