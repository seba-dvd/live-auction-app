package ro.unitbv.liveauction.user.entity;

/** A user's role. In {@code authorities} it is stored as ROLE_USER or ROLE_ADMIN (the CHECK in V1__init.sql). */
public enum Role {
    USER,
    ADMIN;

    /** The value written to {@code authorities.authority}, as Spring Security expects it. */
    public String authority() {
        return "ROLE_" + name();
    }
}
