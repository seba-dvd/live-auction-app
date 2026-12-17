package ro.unitbv.liveauction.user.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import ro.unitbv.liveauction.user.dto.SettlementDto;
import ro.unitbv.liveauction.user.dto.SettlementRequest;
import ro.unitbv.liveauction.user.entity.TransactionType;
import ro.unitbv.liveauction.user.entity.Wallet;
import ro.unitbv.liveauction.user.entity.WalletReservation;
import ro.unitbv.liveauction.user.entity.WalletSettlement;
import ro.unitbv.liveauction.user.entity.WalletTransaction;
import ro.unitbv.liveauction.user.exception.ApiException;
import ro.unitbv.liveauction.user.exception.ErrorCode;
import ro.unitbv.liveauction.user.repository.WalletRepository;
import ro.unitbv.liveauction.user.repository.WalletReservationRepository;
import ro.unitbv.liveauction.user.repository.WalletSettlementRepository;
import ro.unitbv.liveauction.user.repository.WalletTransactionRepository;

/**
 * Settlement of an ended auction (docs/api-contracts.md §8.1), in one transaction and idempotent per auction:
 * the winner pays ({@code PAYMENT}), the seller is paid ({@code PAYOUT}), every other reservation of the auction is
 * released and a {@code wallet_settlements} row is written.
 */
@Service
public class SettlementService {

    private final WalletRepository walletRepository;
    private final WalletReservationRepository reservationRepository;
    private final WalletTransactionRepository transactionRepository;
    private final WalletSettlementRepository settlementRepository;
    private final EntityManager entityManager;
    private final Clock clock;

    public SettlementService(WalletRepository walletRepository, WalletReservationRepository reservationRepository,
            WalletTransactionRepository transactionRepository, WalletSettlementRepository settlementRepository,
            EntityManager entityManager, Clock clock) {
        this.walletRepository = walletRepository;
        this.reservationRepository = reservationRepository;
        this.transactionRepository = transactionRepository;
        this.settlementRepository = settlementRepository;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    /**
     * READ COMMITTED, not MySQL's default REPEATABLE READ: after waiting for the wallet locks, the plain reads below
     * (the settlement row, the reservations) must see what a concurrent settlement has just committed. Under
     * REPEATABLE READ they would still see the snapshot taken before the wait and release the same reservations
     * twice (found by {@code WalletConcurrencyTests}).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SettlementDto settle(SettlementRequest request) {
        long auctionId = request.auctionId();
        if (settlementRepository.existsById(auctionId)) {
            return new SettlementDto(auctionId, true);
        }

        Map<String, Wallet> wallets = lockWallets(request);

        // Checked again under the locks: the seller's wallet is locked by every settlement of this auction, so a
        // concurrent call for the same auction waits above and then sees the row written by the first one.
        if (settlementRepository.existsById(auctionId)) {
            return new SettlementDto(auctionId, true);
        }

        Instant now = Instant.now(clock);
        Wallet seller = wallets.get(request.sellerUsername());
        Wallet winner = request.hasWinner() ? wallets.get(request.winnerUsername()) : null;

        for (WalletReservation reservation : reservationRepository.findByAuctionIdWithWallet(auctionId)) {
            Wallet owner = reservation.getWallet();
            if (!wallets.containsKey(owner.getUsername())) {
                // Created after the owners were read: lock it now and work on fresh copies.
                entityManager.refresh(owner, LockModeType.PESSIMISTIC_WRITE);
                entityManager.refresh(reservation);
            }
            owner.changeReserved(-reservation.getAmount(), now);
            reservationRepository.delete(reservation);
        }

        if (winner != null) {
            long amount = request.amount();
            if (winner.getAvailable() < amount) {
                throw new ApiException(ErrorCode.INSUFFICIENT_FUNDS, "Câștigătorul " + winner.getUsername()
                        + " nu mai are " + amount + " monede disponibile.");
            }
            winner.debit(amount, now);
            transactionRepository.save(new WalletTransaction(winner, TransactionType.PAYMENT, amount, auctionId, now));
            seller.credit(amount, now);
            transactionRepository.save(new WalletTransaction(seller, TransactionType.PAYOUT, amount, auctionId, now));
        }

        settlementRepository.save(new WalletSettlement(auctionId,
                winner == null ? null : winner.getUsername(), seller.getUsername(), request.amount(), now));
        return new SettlementDto(auctionId, false);
    }

    /**
     * Locks ({@code PESSIMISTIC_WRITE}) the wallets of the seller, the winner and every user with a reservation on
     * the auction, in alphabetical order of the username. Two settlements that share wallets therefore always lock
     * them in the same order and cannot deadlock. The map ignores case, like the MySQL collation of {@code users}.
     */
    private Map<String, Wallet> lockWallets(SettlementRequest request) {
        Set<String> usernames = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        usernames.add(request.sellerUsername());
        if (request.hasWinner()) {
            usernames.add(request.winnerUsername());
        }
        usernames.addAll(reservationRepository.findUsernamesByAuctionId(request.auctionId()));

        Map<String, Wallet> wallets = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String username : List.copyOf(usernames)) {
            walletRepository.findByUsernameForUpdate(username).ifPresent(wallet -> wallets.put(username, wallet));
        }
        requireWallet(wallets, request.sellerUsername());
        if (request.hasWinner()) {
            requireWallet(wallets, request.winnerUsername());
        }
        return wallets;
    }

    private static void requireWallet(Map<String, Wallet> wallets, String username) {
        if (!wallets.containsKey(username)) {
            throw ApiException.userNotFound(username);
        }
    }
}
