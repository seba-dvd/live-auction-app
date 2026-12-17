package ro.unitbv.liveauction.user.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * An account: the {@code users} table of Spring Security, exactly as in course 4, slide 17
 * (username, password, enabled). {@code JdbcUserDetailsManager} reads the same rows at login.
 * The roles are the rows of {@code authorities}; email, display name and creation date are in {@link UserProfile}.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @Column(length = 50)
    private String username;

    @Column(nullable = false, length = 500)
    private String password;          // BCrypt hash, never the plain password

    @Column(nullable = false)
    private boolean enabled;          // TINYINT(1) in MySQL

    // authorities has no primary key of its own, so it is a collection of User, not an entity.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "authorities", joinColumns = @JoinColumn(name = "username"))
    private Set<Authority> authorities = new HashSet<>();

    protected User() { }              // required by JPA

    /** A new, enabled account; add at least {@code ROLE_USER} with {@link #addAuthority}. */
    public User(String username, String passwordHash) {
        this.username = username;
        this.password = passwordHash;
        this.enabled = true;
    }

    public void addAuthority(Authority authority) {
        authorities.add(authority);
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Set<Authority> getAuthorities() {
        return Collections.unmodifiableSet(authorities);
    }
}
