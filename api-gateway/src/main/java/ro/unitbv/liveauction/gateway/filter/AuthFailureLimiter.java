package ro.unitbv.liveauction.gateway.filter;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Counts attempts per client in fixed windows, in memory (there is one gateway instance). An attempt is counted when it
 * starts and given back if it does not fail, so many parallel guesses cannot pass before the first one is answered.
 */
class AuthFailureLimiter {

    /** Above this many clients, the finished windows are removed at each new one. */
    static final int CLEANUP_THRESHOLD = 10_000;

    private final int maxFailures;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Window> windows = new HashMap<>();

    AuthFailureLimiter(int maxFailures, Duration window, Clock clock) {
        this.maxFailures = maxFailures;
        this.window = window;
        this.clock = clock;
    }

    /** {@link Duration#ZERO} when the attempt may go on, otherwise how long the client has to wait. */
    synchronized Duration tryStart(String client) {
        Instant now = clock.instant();
        Window current = windows.get(client);
        if (current == null || !now.isBefore(current.end)) {
            if (windows.size() >= CLEANUP_THRESHOLD) {
                windows.values().removeIf(old -> !now.isBefore(old.end));
            }
            current = new Window(now.plus(window));
            windows.put(client, current);
        }
        if (current.attempts >= maxFailures) {
            return Duration.between(now, current.end);
        }
        current.attempts++;
        return Duration.ZERO;
    }

    /** The attempt did not fail: it does not count. */
    synchronized void giveBack(String client) {
        Window current = windows.get(client);
        if (current != null && current.attempts > 0 && --current.attempts == 0) {
            windows.remove(client);
        }
    }

    synchronized int trackedClients() {
        return windows.size();
    }

    private static final class Window {
        private final Instant end;
        private int attempts;

        private Window(Instant end) {
            this.end = end;
        }
    }
}
