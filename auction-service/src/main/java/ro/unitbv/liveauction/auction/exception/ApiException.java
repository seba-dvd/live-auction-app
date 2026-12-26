package ro.unitbv.liveauction.auction.exception;

import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * The base exception of every module: an error with a known {@link ErrorCode}. It carries its own ProblemDetail,
 * which {@link GlobalExceptionHandler} sends as is. The {@code detail} is shown to users, so it never contains secrets.
 */
public class ApiException extends ErrorResponseException {

    private final ErrorCode code;

    public ApiException(ErrorCode code, String detail) {
        this(code, detail, null);
    }

    public ApiException(ErrorCode code, String detail, Throwable cause) {
        super(code.status(), problem(code, detail), cause);
        this.code = code;
    }

    /** The value of the {@code code} property. */
    public String getCode() {
        return code.name();
    }

    private static ProblemDetail problem(ErrorCode code, String detail) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(code.status(), detail);
        body.setProperty("code", code.name());
        return body;
    }
}
