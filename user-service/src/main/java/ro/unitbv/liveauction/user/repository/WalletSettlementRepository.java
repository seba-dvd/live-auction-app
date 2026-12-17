package ro.unitbv.liveauction.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import ro.unitbv.liveauction.user.entity.WalletSettlement;

/** Keyed by the auction id. */
public interface WalletSettlementRepository extends JpaRepository<WalletSettlement, Long> {
}
