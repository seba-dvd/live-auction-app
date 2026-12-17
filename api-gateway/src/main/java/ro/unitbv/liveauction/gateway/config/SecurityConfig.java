package ro.unitbv.liveauction.gateway.config;

import static org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers.pathMatchers;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.util.matcher.AndServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.NegatedServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.OrServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;

import ro.unitbv.liveauction.gateway.exception.ProblemDetailAuthHandlers;

/**
 * The gateway is the only place that validates JWTs (ADR-002, docs/api-contracts.md §2):
 * <ul>
 *   <li>HS256 tokens issued by user-service, checked with the shared {@code app.jwt.secret};</li>
 *   <li>the public routes of §2.3 pass without a token; everything else needs a valid one (401 otherwise);</li>
 *   <li>on a public route an invalid or expired token is ignored and the request goes on as anonymous
 *       ({@link PublicRouteBearerTokenConverter});</li>
 *   <li>401/403 are RFC 9457 ProblemDetail JSON ({@link ProblemDetailAuthHandlers});</li>
 *   <li>{@code X-User-Name} / {@code X-Internal-Key} are handled by {@code UserHeadersFilter}.</li>
 * </ul>
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    public static final String TOKEN_ISSUER = "live-auction-user-service";
    static final int MIN_SECRET_BYTES = 32;

    /**
     * docs/api-contracts.md §2.3. {@code GET /api/auctions/mine} is excluded from {@code GET /api/auctions/**}.
     * {@code /internal/**} is listed only so that it reaches the router, which has no route for it and answers 404.
     */
    static final ServerWebExchangeMatcher PUBLIC_ROUTES = new OrServerWebExchangeMatcher(
            pathMatchers(HttpMethod.OPTIONS, "/**"),
            pathMatchers(HttpMethod.POST, "/api/auth/**"),
            new AndServerWebExchangeMatcher(
                    pathMatchers(HttpMethod.GET, "/api/auctions/**", "/api/bids/auction/**"),
                    new NegatedServerWebExchangeMatcher(pathMatchers(HttpMethod.GET, "/api/auctions/mine"))),
            pathMatchers("/ws/**", "/actuator/health", "/actuator/health/**"),
            pathMatchers("/internal/**"));

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http, ReactiveJwtDecoder jwtDecoder,
            ProblemDetailAuthHandlers problemHandlers) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .cors(Customizer.withDefaults())
                .authorizeExchange(exchanges -> exchanges
                        .matchers(PUBLIC_ROUTES).permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenConverter(new PublicRouteBearerTokenConverter(PUBLIC_ROUTES, jwtDecoder))
                        .jwt(jwt -> jwt.jwtDecoder(jwtDecoder))
                        .authenticationEntryPoint(problemHandlers)
                        .accessDeniedHandler(problemHandlers))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(problemHandlers)
                        .accessDeniedHandler(problemHandlers))
                .build();
    }

    /** Checks the HS256 signature, {@code exp}/{@code nbf} (60 s clock skew) and {@code iss}. */
    @Bean
    ReactiveJwtDecoder reactiveJwtDecoder(@Value("${app.jwt.secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("app.jwt.secret (JWT_SECRET) must have at least "
                    + MIN_SECRET_BYTES + " bytes for HS256");
        }
        SecretKey key = new SecretKeySpec(bytes, "HmacSHA256");
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(TOKEN_ISSUER));
        return decoder;
    }
}
