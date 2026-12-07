package ro.unitbv.liveauction.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * The account data that Spring Security does not need: {@code user_profiles}, 1:1 with {@code users}.
 * The primary key is the user's username ({@code @MapsId}), filled in from {@link #getUser()} on save.
 */
@Entity
@Table(name = "user_profiles")
public class UserProfile {

    @Id
    private String username;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "username")
    private User user;

    @Column(nullable = false, length = 254, unique = true)
    private String email;

    @Column(name = "display_name", nullable = false, length = 60)
    private String displayName;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;        // DATETIME(6), UTC

    protected UserProfile() { }       // required by JPA

    public UserProfile(User user, String email, String displayName, Instant createdAt) {
        this.user = user;
        this.email = email;
        this.displayName = displayName;
        this.createdAt = createdAt;
    }

    /** Changes the editable fields (PUT /api/users/me). */
    public void update(String displayName, String email) {
        this.displayName = displayName;
        this.email = email;
    }

    public String getUsername() {
        return username;
    }

    public User getUser() {
        return user;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
