package ro.unitbv.liveauction.user.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ro.unitbv.liveauction.user.entity.WalletReservation;

public interface WalletReservationRepository extends JpaRepository<WalletReservation, Long> {

    Optional<WalletReservation> findByWalletIdAndAuctionId(Long walletId, long auctionId);

    /** All reservations of one auction, with their wallets (the settlement releases them). */
    @Query("select r from WalletReservation r join fetch r.wallet where r.auctionId = :auctionId")
    List<WalletReservation> findByAuctionIdWithWallet(@Param("auctionId") long auctionId);
}
