package ro.unitbv.liveauction.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ro.unitbv.liveauction.user.entity.UserProfile;

public interface UserProfileRepository extends JpaRepository<UserProfile, String> {

    boolean existsByEmail(String email);

    /** For PUT /api/users/me: is the email used by another account? */
    boolean existsByEmailAndUsernameNot(String email, String username);
}
