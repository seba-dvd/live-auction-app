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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import ro.unitbv.liveauction.user.dto.RegisterRequest;
import ro.unitbv.liveauction.user.dto.UserDto;
import ro.unitbv.liveauction.user.entity.TransactionType;
import ro.unitbv.liveauction.user.entity.User;
import ro.unitbv.liveauction.user.entity.UserProfile;
import ro.unitbv.liveauction.user.entity.Wallet;
import ro.unitbv.liveauction.user.entity.WalletTransaction;
import ro.unitbv.liveauction.user.exception.ApiException;
import ro.unitbv.liveauction.user.exception.ErrorCode;
import ro.unitbv.liveauction.user.repository.UserProfileRepository;
import ro.unitbv.liveauction.user.repository.UserRepository;
import ro.unitbv.liveauction.user.repository.WalletRepository;
import ro.unitbv.liveauction.user.repository.WalletTransactionRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

    @Mock UserRepository userRepository;
    @Mock UserProfileRepository profileRepository;
    @Mock WalletRepository walletRepository;
    @Mock WalletTransactionRepository transactionRepository;
    @Mock PasswordEncoder passwordEncoder;

    AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(userRepository, profileRepository, walletRepository, transactionRepository,
                passwordEncoder, Clock.fixed(NOW, ZoneOffset.UTC), 1000);
    }

    @Test
    void registerCreatesUserRoleProfileWalletAndBonus() {
        when(passwordEncoder.encode("parola-sigura-123")).thenReturn("{bcrypt-hash}");
        when(userRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(profileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(walletRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserDto dto = service.register(request("ana.pop", "ana@example.com"));

        assertThat(dto.username()).isEqualTo("ana.pop");
        assertThat(dto.email()).isEqualTo("ana@example.com");
        assertThat(dto.displayName()).isEqualTo("Ana Pop");
        assertThat(dto.roles()).containsExactly("ROLE_USER");
        assertThat(dto.createdAt()).isEqualTo(NOW);

        ArgumentCaptor<User> user = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(user.capture());
        assertThat(user.getValue().getPassword()).isEqualTo("{bcrypt-hash}");
        assertThat(user.getValue().isEnabled()).isTrue();

        ArgumentCaptor<Wallet> wallet = ArgumentCaptor.forClass(Wallet.class);
        verify(walletRepository).save(wallet.capture());
        assertThat(wallet.getValue().getBalance()).isEqualTo(1000);
        assertThat(wallet.getValue().getReserved()).isZero();

        ArgumentCaptor<WalletTransaction> tx = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(transactionRepository).save(tx.capture());
        assertThat(tx.getValue().getType()).isEqualTo(TransactionType.SIGNUP_BONUS);
        assertThat(tx.getValue().getAmount()).isEqualTo(1000);
        assertThat(tx.getValue().getAuctionId()).isNull();
    }

    @Test
    void registerRejectsTakenUsername() {
        when(userRepository.existsById("ana.pop")).thenReturn(true);

        assertThatThrownBy(() -> service.register(request("ana.pop", "ana@example.com")))
                .isInstanceOfSatisfying(ApiException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.USERNAME_TAKEN));
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void registerRejectsTakenEmail() {
        when(profileRepository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(request("ana.pop", "ana@example.com")))
                .isInstanceOfSatisfying(ApiException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.EMAIL_TAKEN));
        verify(profileRepository, never()).save(any(UserProfile.class));
    }

    @Test
    void registerRejectsPasswordLongerThan72Bytes() {
        // 40 characters, but 80 bytes in UTF-8: BCrypt would silently ignore the end.
        String password = "ă".repeat(40);
        RegisterRequest request = new RegisterRequest("ana.pop", "ana@example.com", password, "Ana Pop");

        assertThatThrownBy(() -> service.register(request))
                .isInstanceOfSatisfying(ApiException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo(ErrorCode.VALIDATION_FAILED));
    }

    private static RegisterRequest request(String username, String email) {
        return new RegisterRequest(username, email, "parola-sigura-123", "Ana Pop");
    }
}
