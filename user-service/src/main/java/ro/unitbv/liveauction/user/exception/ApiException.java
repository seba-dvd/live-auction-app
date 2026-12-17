package ro.unitbv.liveauction.user.exception;

/**
 * A business error with a known {@link ErrorCode}. {@link GlobalExceptionHandler} turns it into a ProblemDetail
 * whose {@code detail} is the message (shown to users, so it never contains secrets) and whose {@code code} is the code.
 */
public class ApiException extends RuntimeException {

    private final ErrorCode code;

    public ApiException(ErrorCode code, String detail) {
        super(detail);
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }

    public static ApiException userNotFound(String username) {
        return new ApiException(ErrorCode.USER_NOT_FOUND, "Utilizatorul " + username + " nu există.");
    }
}
