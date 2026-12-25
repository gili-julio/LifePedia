package com.lifepedia.api.chat;

import com.lifepedia.api.auth.SessionsRevokedEvent;
import com.lifepedia.api.chat.ChatDtos.ChatEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Conexões SSE abertas por usuário (uma por aba, até {@value #MAX_PER_USER}), cada uma presa à sessão ({@code sid}) e à
 * validade do token que a abriu. Fica em memória: vale para uma instância da API só (com mais de uma, trocar por um broker).
 */
@Component
public class ChatStreams {

    static final int MAX_PER_USER = 5;
    private static final long TIMEOUT = Duration.ofMinutes(30).toMillis();
    private static final Logger log = LoggerFactory.getLogger(ChatStreams.class);

    private final Map<UUID, Deque<Stream>> byUser = new ConcurrentHashMap<>();
    private final Clock clock;

    public ChatStreams() {
        this(Clock.systemUTC());
    }

    ChatStreams(Clock clock) {
        this.clock = clock;
    }

    /**
     * Abre o stream da sessão {@code sessionId} até {@code expiresAt} (nulo = sem prazo além do timeout); a aba mais antiga
     * cai se passar do limite (o front reconecta sozinho quando precisa).
     */
    public SseEmitter open(UUID userId, UUID sessionId, Instant expiresAt) {
        SseEmitter emitter = new SseEmitter(TIMEOUT);
        Stream stream = new Stream(emitter, sessionId, expiresAt);
        Deque<Stream> mine = byUser.computeIfAbsent(userId, id -> new ConcurrentLinkedDeque<>());
        mine.addLast(stream);
        while (mine.size() > MAX_PER_USER) {
            Stream oldest = mine.pollFirst();
            if (oldest != null) oldest.emitter().complete();
        }
        Runnable remove = () -> remove(userId, stream);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        send(userId, stream, SseEmitter.event().comment("ok"));
        return emitter;
    }

    /** Depois do commit: manda a mensagem (nova, editada ou apagada) para quem é membro. */
    @TransactionalEventListener
    public void onMessage(ChatEvent event) {
        deliver(event.recipients(), event);
    }

    /** Sessões encerradas (logout, sair dos outros aparelhos, bloqueio): fecha as conexões delas (o token já não vale). */
    @TransactionalEventListener
    public void onSessionsRevoked(SessionsRevokedEvent event) {
        Deque<Stream> streams = byUser.get(event.userId());
        if (streams == null) return;
        for (Stream stream : List.copyOf(streams)) {
            if (event.covers(stream.sessionId())) close(event.userId(), stream);
        }
    }

    /** Mantém a conexão viva atrás de proxies (nginx/Traefik fecham conexão parada) e fecha a de token vencido. */
    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {
        Instant now = clock.instant();
        byUser.forEach((userId, streams) -> streams.forEach(s -> {
            if (s.expiresAt() != null && !s.expiresAt().isAfter(now)) {
                close(userId, s);
            } else {
                send(userId, s, SseEmitter.event().comment("ping"));
            }
        }));
    }

    int openCount(UUID userId) {
        Deque<Stream> streams = byUser.get(userId);
        return streams == null ? 0 : streams.size();
    }

    void deliver(Collection<UUID> userIds, ChatEvent event) {
        for (UUID userId : userIds) {
            Deque<Stream> streams = byUser.get(userId);
            if (streams == null) continue;
            streams.forEach(s -> send(userId, s,
                    SseEmitter.event().name("message").data(event.message(), MediaType.APPLICATION_JSON)));
        }
    }

    private void send(UUID userId, Stream stream, SseEmitter.SseEventBuilder event) {
        try {
            stream.emitter().send(event);
        } catch (IOException | IllegalStateException e) {
            log.debug("Stream do chat fechado: {}", e.getMessage());
            remove(userId, stream);
        }
    }

    private void close(UUID userId, Stream stream) {
        remove(userId, stream);
        stream.emitter().complete();
    }

    private void remove(UUID userId, Stream stream) {
        byUser.computeIfPresent(userId, (id, streams) -> {
            streams.remove(stream);
            return streams.isEmpty() ? null : streams;
        });
    }

    private record Stream(SseEmitter emitter, UUID sessionId, Instant expiresAt) {
    }
}
