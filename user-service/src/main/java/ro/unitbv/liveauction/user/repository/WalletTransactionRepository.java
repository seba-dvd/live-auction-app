package ro.unitbv.liveauction.user.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import ro.unitbv.liveauction.user.entity.WalletTransaction;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    /** The transactions of one wallet; the caller passes the sort (newest first). */
    Page<WalletTransaction> findByWalletId(Long walletId, Pageable pageable);
}
