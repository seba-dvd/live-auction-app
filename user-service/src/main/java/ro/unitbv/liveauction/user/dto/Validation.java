package ro.unitbv.liveauction.user.dto;

/** Validation rules shared by the request records (docs/api-contracts.md §1 and §5.1). */
public final class Validation {

    public static final String USERNAME_REGEX = "^[a-zA-Z0-9_.-]{3,30}$";
    public static final String USERNAME_MESSAGE = "trebuie să respecte " + USERNAME_REGEX;

    /** BCrypt only uses the first 72 bytes of a password. */
    public static final int PASSWORD_MAX_BYTES = 72;

    private Validation() { }
}
