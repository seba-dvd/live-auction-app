package ro.unitbv.liveauction.user.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/**
 * Body of POST /internal/wallet/settlements (docs/api-contracts.md §8.1). Without bids, {@code winnerUsername}
 * and {@code amount} are both {@code null}.
 */
public record SettlementRequest(
        @NotNull @Positive Long auctionId,
        @Pattern(regexp = Validation.USERNAME_REGEX, message = Validation.USERNAME_MESSAGE) String winnerUsername,
        @NotNull @Pattern(regexp = Validation.USERNAME_REGEX, message = Validation.USERNAME_MESSAGE)
        String sellerUsername,
        @Positive Long amount) {

    public boolean hasWinner() {
        return winnerUsername != null;
    }

    @AssertTrue(message = "winnerUsername și amount sunt fie amândouă prezente, fie amândouă null")
    public boolean isWinnerAndAmountConsistent() {
        return (winnerUsername == null) == (amount == null);
    }
}
