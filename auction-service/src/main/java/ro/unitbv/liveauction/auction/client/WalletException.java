package ro.unitbv.liveauction.auction.client;

import ro.unitbv.liveauction.auction.exception.ApiException;
import ro.unitbv.liveauction.auction.exception.ErrorCode;

/**
 * A wallet operation that failed for a reason the caller can report. As an {@link ApiException} it already carries its
 * status and the {@code code} property of docs/api-contracts.md §10.
 */
public class WalletException extends ApiException {

    public static final String INSUFFICIENT_FUNDS = "INSUFFICIENT_FUNDS";
    public static final String SERVICE_UNAVAILABLE = "SERVICE_UNAVAILABLE";

    private WalletException(ErrorCode code, String detail, Throwable cause) {
        super(code, detail, cause);
    }

    static WalletException insufficientFunds(Throwable cause) {
        return new WalletException(ErrorCode.INSUFFICIENT_FUNDS, "Fonduri disponibile insuficiente.", cause);
    }

    static WalletException serviceUnavailable(Throwable cause) {
        return new WalletException(ErrorCode.SERVICE_UNAVAILABLE,
                "Serviciul de portofel nu răspunde. Încearcă din nou.", cause);
    }
}
