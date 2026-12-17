package ro.unitbv.liveauction.user.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ro.unitbv.liveauction.user.entity.Wallet;

public interface WalletRepository extends JpaRepository<Wallet, Long> {

    /** Read only (GET /api/wallet). */
    Optional<Wallet> findByUsername(String username);

    /**
     * {@code SELECT ... FOR UPDATE}: the row stays locked until the transaction ends, so concurrent reservations,
     * top-ups and settlements of the same wallet run one after the other. Call it inside a transaction.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.username = :username")
    Optional<Wallet> findByUsernameForUpdate(@Param("username") String username);
}
