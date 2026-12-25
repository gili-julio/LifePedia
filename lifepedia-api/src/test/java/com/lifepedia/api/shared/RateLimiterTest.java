package com.lifepedia.api.shared;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterTest {

    private final MutableClock clock = new MutableClock();
    private final RateLimiter limiter = new RateLimiter(clock);

    @Test
    void limitsWithinTheWindowAndFreesAfterIt() {
        assertThat(limiter.tryAcquire("k", 2, Duration.ofMinutes(1))).isTrue();
        assertThat(limiter.tryAcquire("k", 2, Duration.ofMinutes(1))).isTrue();
        assertThat(limiter.tryAcquire("k", 2, Duration.ofMinutes(1))).isFalse();
        clock.advance(Duration.ofSeconds(61));
        assertThat(limiter.tryAcquire("k", 2, Duration.ofMinutes(1))).isTrue();
    }

    @Test
    void cleanupUsesTheWindowOfEachKey() {
        assertThat(limiter.tryAcquire("day", 1, Duration.ofDays(1))).isTrue();
        assertThat(limiter.tryAcquire("minute", 1, Duration.ofMinutes(1))).isTrue();
        clock.advance(Duration.ofMinutes(5));
        limiter.cleanup();

        // A chave de 1 minuto sai; a de 1 dia continua contando (antes a limpeza usava a janela de quem chamou).
        assertThat(limiter.size()).isEqualTo(1);
        assertThat(limiter.tryAcquire("day", 1, Duration.ofDays(1))).isFalse();
    }

    @Test
    void recordedFailuresKeepTheirWindowAndTellTheTimeSinceTheLast() {
        limiter.record("fail", Duration.ofMinutes(15));
        clock.advance(Duration.ofSeconds(10));
        limiter.cleanup();
        assertThat(limiter.count("fail", Duration.ofMinutes(15))).isEqualTo(1);
        assertThat(limiter.sinceLast("fail", Duration.ofMinutes(15))).isEqualTo(10_000);
        assertThat(limiter.sinceLast("nada", Duration.ofMinutes(15))).isEqualTo(-1);
        limiter.reset("fail");
        assertThat(limiter.count("fail", Duration.ofMinutes(15))).isZero();
    }

    private static final class MutableClock extends Clock {

        private Instant now = Instant.parse("2026-12-24T12:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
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
