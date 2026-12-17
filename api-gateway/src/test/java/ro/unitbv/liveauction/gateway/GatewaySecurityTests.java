package ro.unitbv.liveauction.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

/**
 * The gateway in front of a fake downstream service that echoes the identity headers it receives, so the tests see
 * exactly what user-service and auction-service would see (docs/api-contracts.md §2).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewaySecurityTests {

    private static final DisposableServer BACKEND = HttpServer.create()
            .host("localhost")
            .port(0)
            .handle((request, response) -> response
                    .header("Content-Type", "application/json")
                    .sendString(Mono.just("{\"userName\":" + quote(request.requestHeaders().get("X-User-Name"))
                            + ",\"internalKey\":" + quote(request.requestHeaders().get("X-Internal-Key")) + "}")))
            .bindNow();

    private final HttpClient http = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    int port;

    @Value("${app.jwt.secret}")
    String secret;

    @DynamicPropertySource
    static void routesToTheEchoBackend(DynamicPropertyRegistry registry) {
        String url = "http://localhost:" + BACKEND.port();
        registry.add("USER_SERVICE_URL", () -> url);
        registry.add("AUCTION_SERVICE_URL", () -> url);
    }

    @AfterAll
    static void stopBackend() {
        BACKEND.disposeNow();
    }

    @Test
    void protectedRouteWithoutTokenIs401ProblemDetail() throws Exception {
        HttpResponse<String> response = get("/api/wallet", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
                type -> assertThat(type).startsWith("application/problem+json"));
        assertThat(response.headers().firstValue("WWW-Authenticate")).hasValue("Bearer");
        assertThat(response.body()).contains("\"code\":\"UNAUTHORIZED\"", "\"status\":401",
                "\"instance\":\"/api/wallet\"");
    }

    @Test
    void protectedRouteWithValidTokenReachesTheServiceWithXUserName() throws Exception {
        HttpResponse<String> response = get("/api/wallet", validToken("ana.pop"));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("{\"userName\":\"ana.pop\",\"internalKey\":null}");
    }

    @Test
    void forgedIdentityHeadersNeverReachTheServices() throws Exception {
        HttpRequest withToken = request("/api/wallet", validToken("ana.pop"))
                .header("X-User-Name", "admin")
                .header("x-internal-key", "guess")
                .build();
        HttpRequest anonymous = request("/api/auctions", null)
                .header("X-USER-NAME", "admin")
                .header("X-Internal-Key", "guess")
                .build();

        assertThat(send(withToken).body()).isEqualTo("{\"userName\":\"ana.pop\",\"internalKey\":null}");
        assertThat(send(anonymous).body()).isEqualTo("{\"userName\":null,\"internalKey\":null}");
    }

    @Test
    void publicRoutesWorkWithoutToken() throws Exception {
        assertThat(get("/api/auctions", null).statusCode()).isEqualTo(200);
        assertThat(get("/api/auctions/42", null).statusCode()).isEqualTo(200);
        assertThat(get("/api/bids/auction/42", null).statusCode()).isEqualTo(200);
        assertThat(send(request("/api/auth/login", null)
                .POST(HttpRequest.BodyPublishers.ofString("{}")).build()).statusCode()).isEqualTo(200);
        assertThat(get("/actuator/health", null).statusCode()).isEqualTo(200);
    }

    @Test
    void myAuctionsIsNotPublic() throws Exception {
        assertThat(get("/api/auctions/mine", null).statusCode()).isEqualTo(401);
        assertThat(get("/api/auctions/mine", validToken("ana.pop")).body()).contains("\"userName\":\"ana.pop\"");
    }

    @Test
    void writesOnPublicPrefixesNeedAToken() throws Exception {
        HttpRequest createAuction = request("/api/auctions", null)
                .POST(HttpRequest.BodyPublishers.ofString("{}")).build();
        HttpRequest placeBid = request("/api/bids", null)
                .POST(HttpRequest.BodyPublishers.ofString("{}")).build();

        assertThat(send(createAuction).statusCode()).isEqualTo(401);
        assertThat(send(placeBid).statusCode()).isEqualTo(401);
    }

    @Test
    void validTokenOnAPublicRouteStillIdentifiesTheUser() throws Exception {
        assertThat(get("/api/auctions/42", validToken("ana.pop")).body()).contains("\"userName\":\"ana.pop\"");
    }

    @Test
    void expiredTokenOnAPublicRoutePassesAsAnonymous() throws Exception {
        HttpResponse<String> response = get("/api/auctions", expiredToken("ana.pop"));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"userName\":null");
    }

    @Test
    void garbageTokenOnAPublicRoutePassesAsAnonymous() throws Exception {
        assertThat(get("/api/auctions", "not-a-jwt").statusCode()).isEqualTo(200);
    }

    @Test
    void expiredOrForeignTokenOnAProtectedRouteIs401() throws Exception {
        assertThat(get("/api/wallet", expiredToken("ana.pop")).statusCode()).isEqualTo(401);
        assertThat(get("/api/wallet", token("ana.pop", "another-secret-of-at-least-32-bytes!!",
                "live-auction-user-service", Instant.now())).statusCode()).isEqualTo(401);
        assertThat(get("/api/wallet", token("ana.pop", secret, "someone-else", Instant.now())).statusCode())
                .isEqualTo(401);
    }

    @Test
    void internalApiIsNotRouted() throws Exception {
        assertThat(get("/internal/wallet/reservations", null).statusCode()).isEqualTo(404);
        assertThat(get("/internal/wallet/reservations", validToken("ana.pop")).statusCode()).isEqualTo(404);
    }

    private String validToken(String username) {
        return token(username, secret, "live-auction-user-service", Instant.now());
    }

    private String expiredToken(String username) {
        return token(username, secret, "live-auction-user-service", Instant.now().minusSeconds(7200));
    }

    private static String token(String username, String secret, String issuer, Instant issuedAt) {
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(username)
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(3600))
                .claim("roles", List.of("ROLE_USER"))
                .build();
        return new NimbusJwtEncoder(new ImmutableSecret<>(key))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        return send(request(path, token).GET().build());
    }

    private HttpRequest.Builder request(String path, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String quote(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}
