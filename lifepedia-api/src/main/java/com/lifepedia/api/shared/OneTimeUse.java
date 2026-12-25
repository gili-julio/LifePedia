package com.lifepedia.api.shared;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Marca de uso único em memória (ex.: {@code state} do OAuth), guardada pela validade de cada chave. */
@Component
public class OneTimeUse {

    private final Map<String, Long> used = new ConcurrentHashMap<>();
    private final Clock clock;

    public OneTimeUse() {
        this(Clock.systemUTC());
    }

    OneTimeUse(Clock clock) {
        this.clock = clock;
    }

    /** true na 1ª vez que a chave aparece dentro de {@code ttl}; depois, false até vencer. */
    public boolean claim(String key, Duration ttl) {
        long now = clock.millis();
        used.values().removeIf(expiresAt -> expiresAt <= now);
        return used.putIfAbsent(key, now + ttl.toMillis()) == null;
    }
}
