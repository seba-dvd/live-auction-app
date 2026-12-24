package ro.unitbv.liveauction.gateway.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetSocketAddress;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;

class ClientAddressTest {

    @Test
    void aDirectClientCannotChooseItsAddress() {
        assertThat(address("203.0.113.7", "198.51.100.1")).isEqualTo("203.0.113.7");
    }

    @Test
    void behindNginxOnlyTheAddressAddedByNginxCounts() {
        assertThat(address("172.18.0.5", "198.51.100.1, 203.0.113.7")).isEqualTo("203.0.113.7");
    }

    @Test
    void aSecondProxyOfOursIsSkipped() {
        assertThat(address("172.18.0.5", "198.51.100.1, 203.0.113.7, 172.18.0.9")).isEqualTo("203.0.113.7");
    }

    @Test
    void withoutAUsableHeaderTheConnectionCounts() {
        assertThat(address("172.18.0.5", null)).isEqualTo("172.18.0.5");
        assertThat(address("172.18.0.5", "example.com")).isEqualTo("172.18.0.5");
        assertThat(address("172.18.0.5", "999.1.1.1")).isEqualTo("172.18.0.5");
    }

    @Test
    void theAddressesOfOneIpv6NetworkAreOneClient() {
        assertThat(address("2001:db8:1:2::1", null)).isEqualTo(address("2001:db8:1:2:ffff::9", null))
                .isNotEqualTo(address("2001:db8:1:3::1", null));
    }

    private static String address(String remote, String forwardedFor) {
        MockServerHttpRequest.BaseBuilder<?> request = MockServerHttpRequest.get("/")
                .remoteAddress(new InetSocketAddress(remote, 1234));
        if (forwardedFor != null) {
            request.header("X-Forwarded-For", forwardedFor);
        }
        return ClientAddress.of(request.build());
    }
}
