package com.lifepedia.api.shared.ai;

import com.lifepedia.api.config.AiProperties;
import com.lifepedia.api.shared.RateLimiter;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Teto da IA contado no banco (não zera no deploy) e um só para todos os recursos. */
class AiQuotaTest {

    private final AiUsageRepository usage = mock(AiUsageRepository.class);
    private final AiProperties properties = new AiProperties("chave", "modelo", Duration.ofSeconds(10), 3, null);

    @Test
    void globalLimitComesFromTheDatabaseAfterARestart() {
        when(usage.countByCreatedAtAfter(any(OffsetDateTime.class))).thenReturn(3L);
        AiQuota quota = new AiQuota(usage, properties, new RateLimiter(), Clock.systemUTC());
        assertThat(quota.tryGlobal()).isFalse();
    }

    @Test
    void memoryStopsBurstsBeforeUsesAreRecorded() {
        when(usage.countByCreatedAtAfter(any(OffsetDateTime.class))).thenReturn(0L);
        AiQuota quota = new AiQuota(usage, properties, new RateLimiter(), Clock.systemUTC());
        assertThat(quota.tryGlobal()).isTrue();
        assertThat(quota.tryGlobal()).isTrue();
        assertThat(quota.tryGlobal()).isTrue();
        assertThat(quota.tryGlobal()).isFalse();
    }

    @Test
    void perPersonLimitIsCountedByFeatureInTheDatabase() {
        UUID user = UUID.randomUUID();
        when(usage.countByUserIdAndFeatureAndCreatedAtAfter(eq(user), eq(AiUsageLog.DEV_DAILY), any(OffsetDateTime.class))).thenReturn(10L);
        AiQuota quota = new AiQuota(usage, properties, new RateLimiter(), Clock.systemUTC());
        assertThat(quota.tryUser(user, AiUsageLog.DEV_DAILY, 10)).isFalse();
        assertThat(quota.tryUser(user, AiUsageLog.SCHOOL_IMPORT, 5)).isTrue();
    }
}
