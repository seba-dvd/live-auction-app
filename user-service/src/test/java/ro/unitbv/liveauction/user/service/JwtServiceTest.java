package ro.unitbv.liveauction.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** The token must decode with the same HS256 secret, exactly as the api-gateway will decode it. */
class JwtServiceTest {

    private static final String SECRET = "test-only-jwt-secret-0123456789abcdef";
    private static final SecretKey KEY =
            new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    private static final Instant NOW = Instant.parse("2026-12-16T10:00:00Z");

    @Test
    void issuesHs256TokenWithTheContractClaims() {
        JwtService service = service(Clock.fixed(NOW, ZoneOffset.UTC));

        JwtService.IssuedToken token = service.issue("ana.pop", List.of("ROLE_USER"));

        // A decoder with a clock in the past: the default validator would reject the fixed 2026 timestamps otherwise.
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(KEY).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(jwt -> org.springframework.security.oauth2.core.OAuth2TokenValidatorResult.success());
        Jwt jwt = decoder.decode(token.value());

        assertThat(token.expiresInSeconds()).isEqualTo(3600);
        assertThat(jwt.getHeaders()).containsEntry("alg", "HS256");
        assertThat(jwt.getSubject()).isEqualTo("ana.pop");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("live-auction-user-service");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ROLE_USER");
        assertThat(jwt.getIssuedAt()).isEqualTo(NOW);
        assertThat(jwt.getExpiresAt()).isEqualTo(NOW.plusSeconds(3600));
    }

    @Test
    void expiredTokenIsRejectedByTheDefaultValidator() {
        JwtService service = service(Clock.fixed(Instant.now().minusSeconds(7200), ZoneOffset.UTC));
        String token = service.issue("ana.pop", List.of("ROLE_USER")).value();

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(KEY).macAlgorithm(MacAlgorithm.HS256).build();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtValidationException.class);
    }

    private static JwtService service(Clock clock) {
        return new JwtService(new NimbusJwtEncoder(new ImmutableSecret<>(KEY)), clock, 60);
    }
}
