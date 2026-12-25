package com.lifepedia.api.shared;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Janela deslizante em memória, por chave; cada chave guarda a própria janela (a limpeza respeita a de cada uma). Vale para
 * uma instância da API e zera ao reiniciar: limite que não pode zerar no deploy é contado no banco.
 */
@Component
public class RateLimiter {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final Map<String, Bucket> hits = new ConcurrentHashMap<>();
    private final Clock clock;

    public RateLimiter() {
        this(Clock.systemUTC());
    }

    RateLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Registra um evento e diz se ainda está dentro do limite. */
    public boolean tryAcquire(String key, int limit, Duration window) {
        long now = clock.millis();
        Bucket bucket = bucket(key, window);
        synchronized (bucket) {
            bucket.evictOld(now);
            if (bucket.events.size() >= limit) return false;
            bucket.events.addLast(now);
        }
        if (hits.size() > CLEANUP_THRESHOLD) cleanup();
        return true;
    }

    /** Eventos na janela, sem registrar um novo. */
    public int count(String key, Duration window) {
        Bucket bucket = hits.get(key);
        if (bucket == null) return 0;
        synchronized (bucket) {
            bucket.widen(window);
            bucket.evictOld(clock.millis());
            return bucket.events.size();
        }
    }

    /** Registra um evento sem limite (ex.: senha errada), guardado pela janela informada. */
    public void record(String key, Duration window) {
        Bucket bucket = bucket(key, window);
        synchronized (bucket) {
            bucket.events.addLast(clock.millis());
        }
        if (hits.size() > CLEANUP_THRESHOLD) cleanup();
    }

    /** Milissegundos desde o último evento da chave dentro da janela; -1 se não houver. */
    public long sinceLast(String key, Duration window) {
        Bucket bucket = hits.get(key);
        if (bucket == null) return -1;
        long now = clock.millis();
        synchronized (bucket) {
            bucket.widen(window);
            bucket.evictOld(now);
            Long last = bucket.events.peekLast();
            return last == null ? -1 : now - last;
        }
    }

    public void reset(String key) {
        hits.remove(key);
    }

    /** Tira as chaves sem evento na própria janela (também roda sozinha a cada 10 minutos). */
    @Scheduled(fixedDelay = 600_000)
    public void cleanup() {
        long now = clock.millis();
        hits.entrySet().removeIf(e -> {
            Bucket bucket = e.getValue();
            synchronized (bucket) {
                bucket.evictOld(now);
                return bucket.events.isEmpty();
            }
        });
    }

    int size() {
        return hits.size();
    }

    private Bucket bucket(String key, Duration window) {
        Bucket bucket = hits.computeIfAbsent(key, k -> new Bucket());
        synchronized (bucket) {
            bucket.widen(window);
        }
        return bucket;
    }

    private static final class Bucket {

        private final Deque<Long> events = new ArrayDeque<>();
        private long windowMillis;

        void widen(Duration window) {
            windowMillis = Math.max(windowMillis, window.toMillis());
        }

        void evictOld(long now) {
            long cutoff = now - windowMillis;
            while (!events.isEmpty() && events.peekFirst() <= cutoff) events.pollFirst();
        }
    }
}
