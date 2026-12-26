package ro.unitbv.liveauction.auction.exception;

import org.springframework.http.HttpStatus;

/** The error codes of auction-service (docs/api-contracts.md §10), each with its HTTP status. */
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),

    // module auction
    AUCTION_NOT_FOUND(HttpStatus.NOT_FOUND),
    INVALID_AUCTION_TIMES(HttpStatus.BAD_REQUEST),
    NOT_AUCTION_OWNER(HttpStatus.FORBIDDEN),
    TOO_MANY_PHOTOS(HttpStatus.BAD_REQUEST),
    UNSUPPORTED_PHOTO_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    PHOTO_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE),
    PHOTO_NOT_FOUND(HttpStatus.NOT_FOUND),
    AUCTION_ENDED(HttpStatus.CONFLICT),

    // module bid
    AUCTION_NOT_ACTIVE(HttpStatus.CONFLICT),
    BID_TOO_LOW(HttpStatus.BAD_REQUEST),
    OWN_AUCTION(HttpStatus.FORBIDDEN),

    // module client (user-service)
    INSUFFICIENT_FUNDS(HttpStatus.CONFLICT),
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
