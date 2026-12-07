package ro.unitbv.liveauction.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.Objects;

/**
 * One row of {@code authorities} (course 4, slide 17): a role of a user.
 * The username column is the join column of {@link User#getAuthorities()}.
 */
@Embeddable
public class Authority {

    @Column(name = "authority", nullable = false, length = 45)
    private String authority;

    protected Authority() { }         // required by JPA

    public Authority(Role role) {
        this.authority = role.authority();
    }

    public String getAuthority() {
        return authority;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Authority other && Objects.equals(authority, other.authority);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(authority);
    }
}
