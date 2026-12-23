package ro.unitbv.liveauction.auction.client;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** The {@link RestClient} of {@link HttpWalletClient}. Not created in the "stub" profile. */
@Configuration
@Profile("!stub")
public class WalletClientConfig {

    @Bean
    RestClient userServiceRestClient(@Value("${app.clients.user-service-url}") String baseUrl,
            @Value("${app.internal-api-key}") String internalKey,
            @Value("${app.clients.connect-timeout}") Duration connectTimeout,
            @Value("${app.clients.read-timeout}") Duration readTimeout) {
        return builder(baseUrl, internalKey, connectTimeout, readTimeout).build();
    }

    /** Without the timeouts, a blocked user-service would keep the lock on the auction row forever. */
    static RestClient.Builder builder(String baseUrl, String internalKey, Duration connectTimeout,
            Duration readTimeout) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader("X-Internal-Key", internalKey);
    }
}
