package ro.unitbv.liveauction.auction.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.time.Duration;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

class HttpWalletClientTest {

    private static final String BASE_URL = "http://user-service:8081";
    private static final String RESERVATIONS = BASE_URL + "/internal/wallet/reservations";
    private static final String SETTLEMENTS = BASE_URL + "/internal/wallet/settlements";

    MockRestServiceServer server;
    HttpWalletClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = WalletClientConfig.builder(BASE_URL, "test-key", Duration.ofSeconds(2),
                Duration.ofSeconds(5));
        server = MockRestServiceServer.bindTo(builder).build();
        client = new HttpWalletClient(builder.build());
    }

    @AfterEach
    void everyExpectedRequestWasSent() {
        server.verify();
    }

    @Test
    void reservePutsTheAmountWithTheInternalKey() {
        server.expect(requestTo(RESERVATIONS))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(header("X-Internal-Key", "test-key"))
                .andExpect(content().json("{\"username\":\"ana.pop\",\"auctionId\":42,\"amount\":180}"))
                .andRespond(withSuccess("""
                        {"username":"ana.pop","auctionId":42,"amount":180,"balance":1000,"reserved":180,"available":820}
                        """, MediaType.APPLICATION_JSON));

        client.reserve("ana.pop", 42, 180);
    }

    @Test
    void releaseDeletesTheReservationWithTheInternalKey() {
        server.expect(requestTo(RESERVATIONS + "?username=ana.pop&auctionId=42"))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header("X-Internal-Key", "test-key"))
                .andRespond(withNoContent());

        client.release("ana.pop", 42);
    }

    @Test
    void settlePostsTheWinnerAndReadsTheAnswer() {
        server.expect(requestTo(SETTLEMENTS))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Key", "test-key"))
                .andExpect(content().json("""
                        {"auctionId":42,"winnerUsername":"ana.pop","sellerUsername":"ion.vanzatorul","amount":180}
                        """))
                .andRespond(withSuccess("{\"auctionId\":42,\"alreadySettled\":true}", MediaType.APPLICATION_JSON));

        SettlementResult result = client.settle(new SettlementRequest(42, "ana.pop", "ion.vanzatorul", 180L));

        assertThat(result).isEqualTo(new SettlementResult(42, true));
    }

    @Test
    void settleWithoutBidsSendsExplicitNulls() {
        server.expect(requestTo(SETTLEMENTS))
                .andExpect(content().json("""
                        {"auctionId":43,"winnerUsername":null,"sellerUsername":"ion.vanzatorul","amount":null}
                        """))
                .andRespond(withSuccess("{\"auctionId\":43,\"alreadySettled\":false}", MediaType.APPLICATION_JSON));

        SettlementResult result = client.settle(new SettlementRequest(43, null, "ion.vanzatorul", null));

        assertThat(result.alreadySettled()).isFalse();
    }

    @Test
    void conflictBecomesInsufficientFunds() {
        server.expect(requestTo(RESERVATIONS)).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body("{\"status\":409,\"code\":\"INSUFFICIENT_FUNDS\"}"));

        assertWalletError(() -> client.reserve("ana.pop", 42, 5000), HttpStatus.CONFLICT, "INSUFFICIENT_FUNDS");
    }

    @Test
    void timeoutBecomesServiceUnavailable() {
        server.expect(requestTo(RESERVATIONS)).andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertWalletError(() -> client.reserve("ana.pop", 42, 180), HttpStatus.SERVICE_UNAVAILABLE,
                "SERVICE_UNAVAILABLE");
    }

    @ParameterizedTest
    @ValueSource(ints = {500, 502, 503})
    void serverErrorBecomesServiceUnavailable(int status) {
        server.expect(requestTo(SETTLEMENTS)).andRespond(withStatus(HttpStatus.valueOf(status)));

        assertWalletError(() -> client.settle(new SettlementRequest(43, null, "ion.vanzatorul", null)),
                HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE");
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 404})
    void otherClientErrorsAreNotHidden(int status) {
        server.expect(requestTo(RESERVATIONS)).andRespond(withStatus(HttpStatus.valueOf(status)));

        assertThatThrownBy(() -> client.reserve("ana.pop", 42, 180))
                .isInstanceOfSatisfying(HttpClientErrorException.class,
                        ex -> assertThat(ex.getStatusCode().value()).isEqualTo(status));
    }

    /** A real socket that accepts the connection and never answers: the configured read timeout must end the call. */
    @Test
    void silentServerIsAbandonedAfterTheReadTimeout() throws IOException {
        try (ServerSocket silent = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            HttpWalletClient realClient = new HttpWalletClient(WalletClientConfig.builder(
                    "http://127.0.0.1:" + silent.getLocalPort(), "test-key", Duration.ofSeconds(2),
                    Duration.ofMillis(200)).build());

            assertWalletError(() -> realClient.reserve("ana.pop", 42, 180), HttpStatus.SERVICE_UNAVAILABLE,
                    "SERVICE_UNAVAILABLE");
        }
    }

    private static void assertWalletError(ThrowingCallable call, HttpStatus status, String code) {
        WalletException ex = catchThrowableOfType(WalletException.class, call);
        assertThat(ex).isNotNull();
        assertThat(ex.getStatusCode()).isEqualTo(status);
        assertThat(ex.getCode()).isEqualTo(code);
        assertThat(ex.getBody().getProperties()).containsEntry("code", code);
    }
}
