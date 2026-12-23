package ro.unitbv.liveauction.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;

/**
 * The limits on {@code /api/auth/**}, in front of a fake user-service that answers with the status in the request's
 * {@code X-Test-Status} header. Every test uses its own client address, as nginx would send it.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.auth-limit.max-failures=3")
class AuthLimitsTests {

    private static final DisposableServer BACKEND = HttpServer.create()
            .host("localhost")
            .port(0)
            .handle((request, response) -> request.receive().then(
                    response.status(Integer.parseInt(request.requestHeaders().get("X-Test-Status"))).send()))
            .bindNow();

    private final HttpClient http = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    int port;

    @DynamicPropertySource
    static void routeToTheFakeUserService(DynamicPropertyRegistry registry) {
        registry.add("USER_SERVICE_URL", () -> "http://localhost:" + BACKEND.port());
    }

    @AfterAll
    static void stopBackend() {
        BACKEND.disposeNow();
    }

    @Test
    void repeatedFailedLoginsAre429ForThatClientOnly() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertThat(post("login", 401, "203.0.113.1", "{}").statusCode()).isEqualTo(401);
        }

        HttpResponse<String> blocked = post("login", 200, "203.0.113.1", "{}");
        assertThat(blocked.statusCode()).isEqualTo(429);
        assertThat(blocked.body()).contains("\"code\":\"TOO_MANY_REQUESTS\"");
        assertThat(blocked.headers().firstValueAsLong("Retry-After").orElseThrow()).isBetween(1L, 301L);
        assertThat(post("login", 200, "203.0.113.2", "{}").statusCode()).isEqualTo(200);
    }

    @Test
    void searchingForTakenUsernamesIsLimitedToo() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertThat(post("register", 409, "203.0.113.3", "{}").statusCode()).isEqualTo(409);
        }

        assertThat(post("register", 409, "203.0.113.3", "{}").statusCode()).isEqualTo(429);
    }

    @Test
    void successfulLoginsAreNotLimited() throws Exception {
        for (int i = 0; i < 10; i++) {
            assertThat(post("login", 200, "203.0.113.4", "{}").statusCode()).isEqualTo(200);
        }
    }

    @Test
    void aHugeBodyIs413ProblemDetail() throws Exception {
        HttpResponse<String> response = post("login", 200, "203.0.113.5", "x".repeat(64 * 1024 + 1));

        assertThat(response.statusCode()).isEqualTo(413);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
                type -> assertThat(type).startsWith("application/problem+json"));
        assertThat(response.body()).contains("\"code\":\"PAYLOAD_TOO_LARGE\"", "\"status\":413",
                "\"instance\":\"/api/auth/login\"");
        assertThat(post("login", 200, "203.0.113.5", "x".repeat(64 * 1024)).statusCode()).isEqualTo(200);
    }

    private HttpResponse<String> post(String action, int answer, String client, String body) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/" + action))
                .header("X-Test-Status", String.valueOf(answer))
                .header("X-Forwarded-For", client)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build(), HttpResponse.BodyHandlers.ofString());
    }
}
