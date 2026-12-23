package ro.unitbv.liveauction.auction.client;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** The whole service starts with and without the "stub" profile, each time with exactly one {@link WalletClient}. */
class WalletClientProfileTests {

    @Nested
    @SpringBootTest
    @ActiveProfiles("test")
    class WithoutStub {

        @Test
        void usesHttp(@Autowired WalletClient client) {
            assertThat(client).isInstanceOf(HttpWalletClient.class);
        }
    }

    @Nested
    @SpringBootTest
    @ActiveProfiles({"test", "stub"})
    class WithStub {

        @Test
        void usesTheStub(@Autowired WalletClient client) {
            assertThat(client).isInstanceOf(StubWalletClient.class);
        }
    }
}
