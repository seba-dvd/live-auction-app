package ro.unitbv.liveauction.user.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Issues the HS256 access tokens described in docs/api-contracts.md §2.1. */
@Service
public class JwtService {

    public static final String ISSUER = "live-auction-user-service";

    private final JwtEncoder jwtEncoder;
    private final Clock clock;
    private final Duration validity;

    public JwtService(JwtEncoder jwtEncoder, Clock clock,
            @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
        this.jwtEncoder = jwtEncoder;
        this.clock = clock;
        this.validity = Duration.ofMinutes(expirationMinutes);
    }

    public IssuedToken issue(String username, List<String> roles) {
        Instant now = Instant.now(clock);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(username)
                .issuedAt(now)
                .expiresAt(now.plus(validity))
                .claim("roles", roles)
                .build();
        // Without an explicit HS256 header, Nimbus looks for an RSA key ("Failed to select a JWK signing key").
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, validity.toSeconds());
    }

    public record IssuedToken(String value, long expiresInSeconds) {

        @Override
        public String toString() {
            return "IssuedToken[expiresInSeconds=" + expiresInSeconds + "]";  // never log the token
        }
    }
}
