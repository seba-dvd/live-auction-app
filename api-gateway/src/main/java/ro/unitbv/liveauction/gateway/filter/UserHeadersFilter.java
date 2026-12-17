package ro.unitbv.liveauction.gateway.filter;

import java.util.Optional;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * On every routed request (HTTP and the WebSocket handshake): removes the identity headers a client may have sent,
 * then adds {@code X-User-Name} = the {@code sub} of the validated JWT, if there is one (docs/api-contracts.md §2.2).
 * The services trust {@code X-User-Name} because only this filter can set it.
 */
@Component
public class UserHeadersFilter implements GlobalFilter, Ordered {

    public static final String USER_NAME = "X-User-Name";
    public static final String INTERNAL_KEY = "X-Internal-Key";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .filter(JwtAuthenticationToken.class::isInstance)
                .map(principal -> Optional.of(((JwtAuthenticationToken) principal).getToken().getSubject()))
                .defaultIfEmpty(Optional.empty())
                .flatMap(username -> {
                    ServerHttpRequest request = exchange.getRequest().mutate()
                            .headers(headers -> {
                                headers.remove(USER_NAME);       // HttpHeaders is case-insensitive
                                headers.remove(INTERNAL_KEY);
                                username.ifPresent(name -> headers.set(USER_NAME, name));
                            })
                            .build();
                    return chain.filter(exchange.mutate().request(request).build());
                });
    }

    /** Before the routing filters, which copy the request headers to the downstream call. */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
