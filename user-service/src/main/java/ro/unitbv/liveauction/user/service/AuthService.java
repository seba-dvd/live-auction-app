package ro.unitbv.liveauction.user.service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ro.unitbv.liveauction.user.dto.RegisterRequest;
import ro.unitbv.liveauction.user.dto.UserDto;
import ro.unitbv.liveauction.user.dto.Validation;
import ro.unitbv.liveauction.user.entity.Authority;
import ro.unitbv.liveauction.user.entity.Role;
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

/** Account creation (docs/api-contracts.md §5.1). */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final long signupBonus;

    public AuthService(UserRepository userRepository, UserProfileRepository profileRepository,
            WalletRepository walletRepository, WalletTransactionRepository transactionRepository,
            PasswordEncoder passwordEncoder, Clock clock, @Value("${app.wallet.signup-bonus}") long signupBonus) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.signupBonus = signupBonus;
    }

    /**
     * Creates, in one transaction: the {@code users} row (BCrypt hash, enabled), {@code ROLE_USER} in
     * {@code authorities}, the profile, the wallet with the sign-up bonus and its {@code SIGNUP_BONUS} transaction.
     */
    @Transactional
    public UserDto register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > Validation.PASSWORD_MAX_BYTES) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "Parola poate avea cel mult 72 de octeți.");
        }
        if (userRepository.existsById(request.username())) {
            throw new ApiException(ErrorCode.USERNAME_TAKEN, "Username-ul este deja folosit.");
        }
        if (profileRepository.existsByEmail(request.email())) {
            throw new ApiException(ErrorCode.EMAIL_TAKEN, "Emailul este deja folosit.");
        }

        Instant now = Instant.now(clock);
        User user = new User(request.username(), passwordEncoder.encode(request.password()));
        user.addAuthority(new Authority(Role.USER));
        // Flush now: the wallet below uses IDENTITY, so its INSERT runs immediately and its FK needs the users row.
        user = userRepository.saveAndFlush(user);

        UserProfile profile = profileRepository.save(
                new UserProfile(user, request.email(), request.displayName(), now));

        Wallet wallet = walletRepository.save(new Wallet(user.getUsername(), signupBonus, now));
        if (signupBonus > 0) {
            transactionRepository.save(
                    new WalletTransaction(wallet, TransactionType.SIGNUP_BONUS, signupBonus, null, now));
        }
        return UserDto.of(user, profile);
    }
}
