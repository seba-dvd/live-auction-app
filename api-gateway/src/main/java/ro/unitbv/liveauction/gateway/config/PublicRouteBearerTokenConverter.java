package ro.unitbv.liveauction.gateway.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.server.authentication.ServerBearerTokenAuthenticationConverter;
import org.springframework.security.web.server.authentication.ServerAuthenticationConverter;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Reads the bearer token like the standard converter, with one exception (ADR-002): on a public route a token that
 * is malformed, expired or wrongly signed is dropped, so the request goes on as anonymous instead of failing with
 * 401. A valid token on a public route is kept, so the services still receive {@code X-User-Name}.
 * <p>
 * Without this, {@code oauth2ResourceServer} rejects a bad token even on {@code permitAll()} routes, because the
 * bearer-token filter runs before authorization: a user with an expired session could not even browse auctions.
 */
class PublicRouteBearerTokenConverter implements ServerAuthenticationConverter {

    private final ServerBearerTokenAuthenticationConverter delegate = new ServerBearerTokenAuthenticationConverter();
    private final ServerWebExchangeMatcher publicRoutes;
    private final ReactiveJwtDecoder jwtDecoder;

    PublicRouteBearerTokenConverter(ServerWebExchangeMatcher publicRoutes, ReactiveJwtDecoder jwtDecoder) {
        this.publicRoutes = publicRoutes;
        this.jwtDecoder = jwtDecoder;
    }

    @Override
    public Mono<Authentication> convert(ServerWebExchange exchange) {
        return publicRoutes.matches(exchange).flatMap(match -> {
            if (!match.isMatch()) {
                return delegate.convert(exchange);
            }
            return delegate.convert(exchange)
                    .filterWhen(token -> jwtDecoder.decode(((BearerTokenAuthenticationToken) token).getToken())
                            .thenReturn(true)
                            .onErrorReturn(false))
                    .onErrorResume(error -> Mono.empty());
        });
    }
}
