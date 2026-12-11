package dev.marginalia.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Sliding-window limiter for failed sign-ins, held in memory. Good enough for a single instance;
 * with several instances the counters would need to live in Redis or the database.
 */
public class LoginAttemptLimiter {

    private static final int PRUNE_THRESHOLD = 10_000;

    private final int maxFailures;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Deque<Instant>> failures = new HashMap<>();

    public LoginAttemptLimiter(int maxFailures, Duration window, Clock clock) {
        this.maxFailures = maxFailures;
        this.window = window;
        this.clock = clock;
    }

    public synchronized boolean isBlocked(String key) {
        Deque<Instant> recent = recentFailures(key);
        return recent != null && recent.size() >= maxFailures;
    }

    /** How long until the oldest counted failure ages out and one more attempt is allowed. */
    public synchronized Duration retryAfter(String key) {
        Deque<Instant> recent = recentFailures(key);
        if (recent == null || recent.size() < maxFailures) {
            return Duration.ZERO;
        }
        Duration wait = Duration.between(clock.instant(), recent.peekFirst().plus(window));
        return wait.isNegative() ? Duration.ZERO : wait;
    }

    public synchronized void recordFailure(String key) {
        if (failures.size() > PRUNE_THRESHOLD) {
            failures.values().removeIf(deque -> {
                evictOld(deque);
                return deque.isEmpty();
            });
        }
        Deque<Instant> recent = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
        evictOld(recent);
        recent.addLast(clock.instant());
    }

    public synchronized void reset(String key) {
        failures.remove(key);
    }

    private Deque<Instant> recentFailures(String key) {
        Deque<Instant> recent = failures.get(key);
        if (recent == null) {
            return null;
        }
        evictOld(recent);
        if (recent.isEmpty()) {
            failures.remove(key);
            return null;
        }
        return recent;
    }

    private void evictOld(Deque<Instant> recent) {
        Instant cutoff = clock.instant().minus(window);
        while (!recent.isEmpty() && !recent.peekFirst().isAfter(cutoff)) {
            recent.removeFirst();
        }
    }
}
