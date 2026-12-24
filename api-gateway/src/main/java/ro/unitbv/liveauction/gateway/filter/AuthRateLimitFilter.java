package ro.unitbv.liveauction.gateway.filter;

import java.time.Clock;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import ro.unitbv.liveauction.gateway.exception.ProblemDetailAuthHandlers;

/**
 * Slows down password guessing (401 on login) and searching for existing accounts (409 on register): after
 * {@code app.auth-limit.max-failures} such answers in one window, the client address gets 429
 * {@code TOO_MANY_REQUESTS}. Only failures count, so many people can log in from the same network, and no account is
 * ever locked: otherwise anyone could keep a rival out of an auction by failing logins in their name.
 */
@Component
public class AuthRateLimitFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(AuthRateLimitFilter.class);
    private static final ServerWebExchangeMatcher AUTH_ROUTES =
            ServerWebExchangeMatchers.pathMatchers(HttpMethod.POST, "/api/auth/**");

    private final AuthFailureLimiter limiter;

    public AuthRateLimitFilter(@Value("${app.auth-limit.max-failures}") int maxFailures,
            @Value("${app.auth-limit.window}") Duration window, Clock clock) {
        this.limiter = new AuthFailureLimiter(maxFailures, window, clock);
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return AUTH_ROUTES.matches(exchange)
                .flatMap(match -> match.isMatch() ? limit(exchange, chain) : chain.filter(exchange));
    }

    private Mono<Void> limit(ServerWebExchange exchange, GatewayFilterChain chain) {
        String client = ClientAddress.of(exchange.getRequest());
        Duration wait = limiter.tryStart(client);
        if (!wait.isZero()) {
            log.warn("Too many failed logins or registrations from {}", client);
            exchange.getResponse().getHeaders().set(HttpHeaders.RETRY_AFTER, String.valueOf(wait.toSeconds() + 1));
            return ProblemDetailAuthHandlers.write(exchange, HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_REQUESTS",
                    "Prea multe încercări eșuate. Încearcă din nou mai târziu.");
        }
        return chain.filter(exchange)
                .doOnSuccess(done -> {
                    if (!isFailure(exchange.getResponse().getStatusCode())) {
                        limiter.giveBack(client);
                    }
                })
                .doOnError(error -> limiter.giveBack(client));   // user-service is down: not the client's fault
    }

    private static boolean isFailure(HttpStatusCode status) {
        return status != null && (status.isSameCodeAs(HttpStatus.UNAUTHORIZED)
                || status.isSameCodeAs(HttpStatus.CONFLICT));
    }

    /** Right after {@link UserHeadersFilter}, before the routing filters. */
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}
