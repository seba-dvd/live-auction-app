package ro.unitbv.liveauction.user.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import ro.unitbv.liveauction.user.dto.ReservationDto;
import ro.unitbv.liveauction.user.dto.ReservationRequest;
import ro.unitbv.liveauction.user.entity.Wallet;
import ro.unitbv.liveauction.user.entity.WalletReservation;
import ro.unitbv.liveauction.user.exception.ApiException;
import ro.unitbv.liveauction.user.exception.ErrorCode;
import ro.unitbv.liveauction.user.repository.WalletRepository;
import ro.unitbv.liveauction.user.repository.WalletReservationRepository;

/**
 * Reservations made by auction-service when a bid is placed or beaten (docs/api-contracts.md §8.1).
 * Every method locks the wallet row first ({@code PESSIMISTIC_WRITE}), so concurrent bids of the same user never
 * reserve more than the balance. READ COMMITTED makes the reads after the lock see the latest commits (see
 * {@link SettlementService#settle}).
 */
@Service
public class ReservationService {

    private final WalletRepository walletRepository;
    private final WalletReservationRepository reservationRepository;
    private final Clock clock;

    public ReservationService(WalletRepository walletRepository, WalletReservationRepository reservationRepository,
            Clock clock) {
        this.walletRepository = walletRepository;
        this.reservationRepository = reservationRepository;
        this.clock = clock;
    }

    /**
     * Sets the user's reservation for the auction to {@code amount} (it does not add). Idempotent: the same call
     * twice leaves the same state. Needs {@code available + currentReservation >= amount}.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReservationDto reserve(ReservationRequest request) {
        Wallet wallet = walletRepository.findByUsernameForUpdate(request.username())
                .orElseThrow(() -> ApiException.userNotFound(request.username()));
        long auctionId = request.auctionId();
        long amount = request.amount();

        Optional<WalletReservation> existing =
                reservationRepository.findByWalletIdAndAuctionId(wallet.getId(), auctionId);
        long current = existing.map(WalletReservation::getAmount).orElse(0L);
        if (wallet.getAvailable() + current < amount) {
            throw new ApiException(ErrorCode.INSUFFICIENT_FUNDS, "Fonduri disponibile insuficiente: ai "
                    + (wallet.getAvailable() + current) + " monede pentru această licitație, iar oferta cere "
                    + amount + ".");
        }

        Instant now = Instant.now(clock);
        wallet.changeReserved(amount - current, now);
        if (existing.isPresent()) {
            existing.get().changeAmount(amount, now);
        } else {
            reservationRepository.save(new WalletReservation(wallet, auctionId, amount, now));
        }
        return ReservationDto.of(wallet, auctionId, amount);
    }

    /** Releases the reservation; nothing happens (and no error) when there is none. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void release(String username, long auctionId) {
        walletRepository.findByUsernameForUpdate(username).ifPresent(wallet ->
                reservationRepository.findByWalletIdAndAuctionId(wallet.getId(), auctionId).ifPresent(reservation -> {
                    wallet.changeReserved(-reservation.getAmount(), Instant.now(clock));
                    reservationRepository.delete(reservation);
                }));
    }
}
