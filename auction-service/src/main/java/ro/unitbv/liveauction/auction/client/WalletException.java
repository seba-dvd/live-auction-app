package ro.unitbv.liveauction.auction.client;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * A wallet operation that failed for a reason the caller can report. It already carries the ProblemDetail with the
 * {@code code} property of docs/api-contracts.md §10, so Spring MVC knows its status and body.
 */
public class WalletException extends ErrorResponseException {

    public static final String INSUFFICIENT_FUNDS = "INSUFFICIENT_FUNDS";
    public static final String SERVICE_UNAVAILABLE = "SERVICE_UNAVAILABLE";

    private final String code;

    private WalletException(HttpStatus status, String code, String detail, Throwable cause) {
        super(status, problem(status, code, detail), cause);
        this.code = code;
    }

    static WalletException insufficientFunds(Throwable cause) {
        return new WalletException(HttpStatus.CONFLICT, INSUFFICIENT_FUNDS, "Fonduri disponibile insuficiente.", cause);
    }

    static WalletException serviceUnavailable(Throwable cause) {
        return new WalletException(HttpStatus.SERVICE_UNAVAILABLE, SERVICE_UNAVAILABLE,
                "Serviciul de portofel nu răspunde. Încearcă din nou.", cause);
    }

    public String getCode() {
        return code;
    }

    private static ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detail);
        body.setProperty("code", code);
        return body;
    }
}
