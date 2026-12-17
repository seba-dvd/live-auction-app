package ro.unitbv.liveauction.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ro.unitbv.liveauction.user.dto.ReservationDto;
import ro.unitbv.liveauction.user.dto.ReservationRequest;
import ro.unitbv.liveauction.user.entity.Wallet;
import ro.unitbv.liveauction.user.entity.WalletReservation;
import ro.unitbv.liveauction.user.exception.ApiException;
import ro.unitbv.liveauction.user.exception.ErrorCode;
import ro.unitbv.liveauction.user.repository.WalletRepository;
import ro.unitbv.liveauction.user.repository.WalletReservationRepository;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

    @Mock WalletRepository walletRepository;
    @Mock WalletReservationRepository reservationRepository;

    ReservationService service;
    Wallet wallet;

    @BeforeEach
    void setUp() {
        service = new ReservationService(walletRepository, reservationRepository, Clock.fixed(NOW, ZoneOffset.UTC));
        wallet = new Wallet("ana.pop", 1000, NOW);
    }

    @Test
    void firstReservationReservesTheAmount() {
        givenLockedWallet();
        when(reservationRepository.findByWalletIdAndAuctionId(wallet.getId(), 42L)).thenReturn(Optional.empty());

        ReservationDto dto = service.reserve(new ReservationRequest("ana.pop", 42L, 150L));

        assertThat(dto.amount()).isEqualTo(150);
        assertThat(dto.reserved()).isEqualTo(150);
        assertThat(dto.available()).isEqualTo(850);
        ArgumentCaptor<WalletReservation> saved = ArgumentCaptor.forClass(WalletReservation.class);
        verify(reservationRepository).save(saved.capture());
        assertThat(saved.getValue().getAmount()).isEqualTo(150);
        assertThat(saved.getValue().getAuctionId()).isEqualTo(42);
    }

    @Test
    void secondReservationOnTheSameAuctionSetsTheAmountInsteadOfAdding() {
        givenLockedWallet();
        wallet.changeReserved(150, NOW);
        WalletReservation existing = new WalletReservation(wallet, 42L, 150L, NOW);
        when(reservationRepository.findByWalletIdAndAuctionId(wallet.getId(), 42L))
                .thenReturn(Optional.of(existing));

        ReservationDto dto = service.reserve(new ReservationRequest("ana.pop", 42L, 200L));

        assertThat(dto.reserved()).isEqualTo(200);          // not 350
        assertThat(existing.getAmount()).isEqualTo(200);
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void theCurrentReservationCountsTowardsTheFunds() {
        givenLockedWallet();
        wallet.changeReserved(900, NOW);                     // 600 on auction 42 + 300 elsewhere
        WalletReservation existing = new WalletReservation(wallet, 42L, 600L, NOW);
        when(reservationRepository.findByWalletIdAndAuctionId(wallet.getId(), 42L))
                .thenReturn(Optional.of(existing));

        // available 100 + current 600 = 700 >= 700
        ReservationDto dto = service.reserve(new ReservationRequest("ana.pop", 42L, 700L));

        assertThat(dto.reserved()).isEqualTo(1000);
        assertThat(dto.available()).isZero();
    }

    @Test
    void reservationAboveTheFundsIs409InsufficientFunds() {
        givenLockedWallet();
        wallet.changeReserved(900, NOW);
        when(reservationRepository.findByWalletIdAndAuctionId(wallet.getId(), 42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reserve(new ReservationRequest("ana.pop", 42L, 101L)))
                .isInstanceOfSatisfying(ApiException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.INSUFFICIENT_FUNDS));
        assertThat(wallet.getReserved()).isEqualTo(900);
    }

    @Test
    void unknownUserIs404() {
        when(walletRepository.findByUsernameForUpdate("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reserve(new ReservationRequest("ghost", 42L, 1L)))
                .isInstanceOfSatisfying(ApiException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.USER_NOT_FOUND));
    }

    @Test
    void releaseFreesTheReservationAndDeletesIt() {
        givenLockedWallet();
        wallet.changeReserved(150, NOW);
        WalletReservation existing = new WalletReservation(wallet, 42L, 150L, NOW);
        when(reservationRepository.findByWalletIdAndAuctionId(wallet.getId(), 42L))
                .thenReturn(Optional.of(existing));

        service.release("ana.pop", 42L);

        assertThat(wallet.getReserved()).isZero();
        verify(reservationRepository).delete(existing);
    }

    @Test
    void releaseWithoutReservationOrWalletDoesNothing() {
        givenLockedWallet();
        when(reservationRepository.findByWalletIdAndAuctionId(wallet.getId(), 42L)).thenReturn(Optional.empty());
        when(walletRepository.findByUsernameForUpdate("ghost")).thenReturn(Optional.empty());

        service.release("ana.pop", 42L);
        service.release("ghost", 42L);

        verify(reservationRepository, never()).delete(any());
        assertThat(wallet.getReserved()).isZero();
    }

    private void givenLockedWallet() {
        when(walletRepository.findByUsernameForUpdate("ana.pop")).thenReturn(Optional.of(wallet));
    }
}
