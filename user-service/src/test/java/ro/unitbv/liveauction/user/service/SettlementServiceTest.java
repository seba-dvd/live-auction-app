package ro.unitbv.liveauction.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ro.unitbv.liveauction.user.dto.SettlementDto;
import ro.unitbv.liveauction.user.dto.SettlementRequest;
import ro.unitbv.liveauction.user.entity.Wallet;
import ro.unitbv.liveauction.user.repository.WalletRepository;
import ro.unitbv.liveauction.user.repository.WalletReservationRepository;
import ro.unitbv.liveauction.user.repository.WalletSettlementRepository;
import ro.unitbv.liveauction.user.repository.WalletTransactionRepository;

/** The rules that are hard to see through the API: lock order and the early exit of a repeated call. */
@ExtendWith(MockitoExtension.class)
class SettlementServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

    @Mock WalletRepository walletRepository;
    @Mock WalletReservationRepository reservationRepository;
    @Mock WalletTransactionRepository transactionRepository;
    @Mock WalletSettlementRepository settlementRepository;
    @Mock EntityManager entityManager;

    SettlementService service;

    @BeforeEach
    void setUp() {
        service = new SettlementService(walletRepository, reservationRepository, transactionRepository,
                settlementRepository, entityManager, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void walletsAreLockedInAlphabeticalOrderOfTheUsername() {
        when(reservationRepository.findUsernamesByAuctionId(42L)).thenReturn(List.of("mara", "Bob", "alice"));
        when(walletRepository.findByUsernameForUpdate(anyString()))
                .thenAnswer(inv -> Optional.of(new Wallet(inv.getArgument(0), 1000, NOW)));

        service.settle(new SettlementRequest(42L, "Bob", "zed.seller", 100L));

        InOrder order = inOrder(walletRepository);
        order.verify(walletRepository).findByUsernameForUpdate("alice");
        order.verify(walletRepository).findByUsernameForUpdate("Bob");
        order.verify(walletRepository).findByUsernameForUpdate("mara");
        order.verify(walletRepository).findByUsernameForUpdate("zed.seller");
    }

    @Test
    void anAlreadySettledAuctionChangesNothing() {
        when(settlementRepository.existsById(42L)).thenReturn(true);

        SettlementDto dto = service.settle(new SettlementRequest(42L, "ana", "ion", 180L));

        assertThat(dto.alreadySettled()).isTrue();
        verify(walletRepository, never()).findByUsernameForUpdate(anyString());
        verify(transactionRepository, never()).save(any());
        verify(settlementRepository, never()).save(any());
    }
}
