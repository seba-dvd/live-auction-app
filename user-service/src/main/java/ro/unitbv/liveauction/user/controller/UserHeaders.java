package ro.unitbv.liveauction.user.controller;

/** The headers set by the api-gateway and by auction-service (docs/api-contracts.md §2.4). */
public final class UserHeaders {

    /** The caller's username, added by the api-gateway from the JWT {@code sub}; never parsed from a JWT here. */
    public static final String USER_NAME = "X-User-Name";

    /** The shared key of service-to-service calls on {@code /internal/**}. */
    public static final String INTERNAL_KEY = "X-Internal-Key";

    private UserHeaders() { }
}
