package ro.unitbv.liveauction.gateway.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthFailureLimiterTest {

    private static final Instant NOW = Instant.parse("2026-12-22T10:00:00Z");

    private final Clock clock = mock(Clock.class);
    private final AuthFailureLimiter limiter = new AuthFailureLimiter(2, Duration.ofMinutes(5), clock);

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(NOW);
    }

    @Test
    void blocksAfterTheLimitUntilTheWindowEnds() {
        assertThat(limiter.tryStart("a")).isZero();
        assertThat(limiter.tryStart("a")).isZero();
        assertThat(limiter.tryStart("a")).isEqualTo(Duration.ofMinutes(5));
        assertThat(limiter.tryStart("b")).isZero();

        when(clock.instant()).thenReturn(NOW.plus(Duration.ofMinutes(5)));
        assertThat(limiter.tryStart("a")).isZero();
    }

    @Test
    void attemptsThatDoNotFailAreNotCounted() {
        for (int i = 0; i < 10; i++) {
            assertThat(limiter.tryStart("a")).isZero();
            limiter.giveBack("a");
        }
        assertThat(limiter.trackedClients()).isZero();
    }

    @Test
    void finishedWindowsAreRemoved() {
        for (int i = 0; i < AuthFailureLimiter.CLEANUP_THRESHOLD; i++) {
            limiter.tryStart("client-" + i);
        }
        when(clock.instant()).thenReturn(NOW.plus(Duration.ofMinutes(6)));
        limiter.tryStart("new");

        assertThat(limiter.trackedClients()).isEqualTo(1);
    }
}
