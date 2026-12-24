package ro.unitbv.liveauction.gateway.filter;

import java.util.List;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

import ro.unitbv.liveauction.gateway.exception.ProblemDetailAuthHandlers;

/**
 * The route filter {@code BodyLimit=<size>}: a request whose {@code Content-Length} is larger gets 413
 * {@code PAYLOAD_TOO_LARGE} and never reaches the service. Used instead of Spring's {@code RequestSize}, which answers
 * without a body, while every error of the API is a ProblemDetail (docs/api-contracts.md §3).
 */
@Component
public class BodyLimitGatewayFilterFactory extends AbstractGatewayFilterFactory<BodyLimitGatewayFilterFactory.Config> {

    public BodyLimitGatewayFilterFactory() {
        super(Config.class);
    }

    @Override
    public List<String> shortcutFieldOrder() {
        return List.of("maxSize");
    }

    @Override
    public GatewayFilter apply(Config config) {
        long maxBytes = config.getMaxSize().toBytes();
        return (exchange, chain) -> {
            if (exchange.getRequest().getHeaders().getContentLength() <= maxBytes) {   // -1 when it is not sent
                return chain.filter(exchange);
            }
            return ProblemDetailAuthHandlers.write(exchange, HttpStatus.CONTENT_TOO_LARGE, "PAYLOAD_TOO_LARGE",
                    "Corpul cererii este prea mare.");
        };
    }

    public static class Config {

        private DataSize maxSize = DataSize.ofKilobytes(64);

        public DataSize getMaxSize() {
            return maxSize;
        }

        public void setMaxSize(DataSize maxSize) {
            this.maxSize = maxSize;
        }
    }
}
