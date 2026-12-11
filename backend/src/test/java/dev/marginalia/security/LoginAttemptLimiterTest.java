package dev.marginalia.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginAttemptLimiterTest {

    private MutableClock clock;
    private LoginAttemptLimiter limiter;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-10T10:00:00Z"));
        limiter = new LoginAttemptLimiter(3, Duration.ofMinutes(10), clock);
    }

    @Test
    void nobodyIsBlockedToStartWith() {
        assertThat(limiter.isBlocked("a@example.com")).isFalse();
        assertThat(limiter.retryAfter("a@example.com")).isEqualTo(Duration.ZERO);
    }

    @Test
    void blocksOnceTheLimitIsReached() {
        limiter.recordFailure("a@example.com");
        limiter.recordFailure("a@example.com");
        assertThat(limiter.isBlocked("a@example.com")).isFalse();
        limiter.recordFailure("a@example.com");
        assertThat(limiter.isBlocked("a@example.com")).isTrue();
    }

    @Test
    void reportsHowLongUntilTheOldestFailureAgesOut() {
        limiter.recordFailure("a@example.com");
        clock.advance(Duration.ofMinutes(1));
        limiter.recordFailure("a@example.com");
        clock.advance(Duration.ofMinutes(1));
        limiter.recordFailure("a@example.com");
        assertThat(limiter.retryAfter("a@example.com")).isEqualTo(Duration.ofMinutes(8));
    }

    @Test
    void unblocksWhenTheWindowHasPassed() {
        limiter.recordFailure("a@example.com");
        limiter.recordFailure("a@example.com");
        limiter.recordFailure("a@example.com");
        clock.advance(Duration.ofMinutes(10));
        assertThat(limiter.isBlocked("a@example.com")).isFalse();
    }

    @Test
    void aSuccessfulSignInClearsTheCounter() {
        limiter.recordFailure("a@example.com");
        limiter.recordFailure("a@example.com");
        limiter.recordFailure("a@example.com");
        limiter.reset("a@example.com");
        assertThat(limiter.isBlocked("a@example.com")).isFalse();
    }

    @Test
    void keysAreIndependent() {
        limiter.recordFailure("a@example.com");
        limiter.recordFailure("a@example.com");
        limiter.recordFailure("a@example.com");
        assertThat(limiter.isBlocked("b@example.com")).isFalse();
    }

    @Test
    void failuresOutsideTheWindowDoNotCount() {
        limiter.recordFailure("a@example.com");
        limiter.recordFailure("a@example.com");
        clock.advance(Duration.ofMinutes(11));
        limiter.recordFailure("a@example.com");
        assertThat(limiter.isBlocked("a@example.com")).isFalse();
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant start) {
            this.now = start;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
