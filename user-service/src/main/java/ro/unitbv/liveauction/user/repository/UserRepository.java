package ro.unitbv.liveauction.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ro.unitbv.liveauction.user.entity.User;

/** The {@code users} rows (with their {@code authorities}); the primary key is the username. */
public interface UserRepository extends JpaRepository<User, String> {
}
