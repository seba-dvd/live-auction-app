package ro.unitbv.liveauction.user.service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ro.unitbv.liveauction.user.dto.LoginRequest;
import ro.unitbv.liveauction.user.dto.LoginResponse;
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

/** Account creation and login (docs/api-contracts.md §5.1–5.2). */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserService userService;
    private final Clock clock;
    private final long signupBonus;

    public AuthService(UserRepository userRepository, UserProfileRepository profileRepository,
            WalletRepository walletRepository, WalletTransactionRepository transactionRepository,
            PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager, JwtService jwtService,
            UserService userService, Clock clock, @Value("${app.wallet.signup-bonus}") long signupBonus) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userService = userService;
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

    /**
     * Checks the credentials with the {@code DaoAuthenticationProvider} over {@code JdbcUserDetailsManager} and
     * issues a JWT. Unknown user, wrong password and disabled account all give the same 401, so the answer does not
     * reveal which usernames exist. A failure of the login itself (such as the database being down) is not a 401: it
     * goes on and becomes a 500.
     */
    public LoginResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > Validation.PASSWORD_MAX_BYTES) {
            throw loginFailed(request.username());
        }
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        } catch (AuthenticationServiceException ex) {
            throw ex;
        } catch (AuthenticationException ex) {
            throw loginFailed(request.username());
        }
        // The name comes from the users row, so the token always carries the stored spelling of the username.
        String username = authentication.getName();
        // The roles come from the authorities table, not from the Authentication: Spring Security 7 also adds
        // factor authorities such as FACTOR_PASSWORD there, which are not roles and must not reach the token.
        UserDto user = userService.getMe(username);
        JwtService.IssuedToken token = jwtService.issue(username, user.roles());
        return new LoginResponse(token.value(), "Bearer", token.expiresInSeconds(), user);
    }

    /**
     * Only a well-formed username is logged: anything else could forge log lines, or be a password typed in the wrong
     * field.
     */
    private static ApiException loginFailed(String username) {
        log.warn("Failed login for {}", username.matches(Validation.USERNAME_REGEX) ? username : "<invalid username>");
        return new ApiException(ErrorCode.INVALID_CREDENTIALS, "Username sau parolă greșită.");
    }
}
