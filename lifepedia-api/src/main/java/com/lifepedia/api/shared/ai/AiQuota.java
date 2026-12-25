package com.lifepedia.api.shared.ai;

import com.lifepedia.api.config.AiProperties;
import com.lifepedia.api.shared.RateLimiter;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Tetos diários da IA (últimas 24 h) contados no banco ({@code ai_usage}), para não zerar no deploy, mais a memória contra
 * rajada (pedidos juntos antes de o uso ser gravado). {@code AI_DAILY_LIMIT} é um só, somando todos os recursos.
 */
@Service
public class AiQuota {

    static final String GLOBAL_KEY = "ai:all";
    private static final Duration DAY = Duration.ofDays(1);

    private final AiUsageRepository usage;
    private final AiProperties properties;
    private final RateLimiter rateLimiter;
    private final Clock clock;

    public AiQuota(AiUsageRepository usage, AiProperties properties, RateLimiter rateLimiter, Clock clock) {
        this.usage = usage;
        this.properties = properties;
        this.rateLimiter = rateLimiter;
        this.clock = clock;
    }

    /** Reserva um uso no teto global; false = acabou o do dia. */
    public boolean tryGlobal() {
        int limit = properties.dailyLimit();
        if (usage.countByCreatedAtAfter(since()) >= limit) return false;
        return rateLimiter.tryAcquire(GLOBAL_KEY, limit, DAY);
    }

    /** Reserva um uso no teto diário da pessoa naquele recurso ({@link AiUsageLog}); false = acabou o dela. */
    public boolean tryUser(UUID userId, String feature, int limit) {
        if (usage.countByUserIdAndFeatureAndCreatedAtAfter(userId, feature, since()) >= limit) return false;
        return rateLimiter.tryAcquire("ai:" + feature + ":" + userId, limit, DAY);
    }

    /** Usos nas últimas 24 h somando todos os recursos (painel do admin). */
    public long usedToday() {
        return usage.countByCreatedAtAfter(since());
    }

    private OffsetDateTime since() {
        return OffsetDateTime.now(clock).minus(DAY);
    }
}
