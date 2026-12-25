package com.lifepedia.api.chat;

import com.lifepedia.api.auth.SessionsRevokedEvent;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Logout de uma sessão fecha só os streams dela; sair dos outros mantém o atual; sair de tudo fecha todos; token vencido fecha. */
class ChatStreamsTest {

    private static final Instant NOW = Instant.parse("2026-12-24T12:00:00Z");

    private final ChatStreams streams = new ChatStreams(Clock.fixed(NOW, ZoneOffset.UTC));
    private final UUID user = UUID.randomUUID();
    private final UUID laptop = UUID.randomUUID();
    private final UUID phone = UUID.randomUUID();

    @Test
    void logoutClosesOnlyThatSession() {
        streams.open(user, laptop, NOW.plus(Duration.ofHours(1)));
        streams.open(user, phone, NOW.plus(Duration.ofHours(1)));
        streams.onSessionsRevoked(SessionsRevokedEvent.one(user, laptop));
        assertThat(streams.openCount(user)).isEqualTo(1);
        streams.onSessionsRevoked(SessionsRevokedEvent.one(user, laptop));
        assertThat(streams.openCount(user)).isEqualTo(1);
    }

    @Test
    void signOutOthersKeepsCurrentAndRevokeAllClosesEverything() {
        streams.open(user, laptop, NOW.plus(Duration.ofHours(1)));
        streams.open(user, phone, NOW.plus(Duration.ofHours(1)));
        streams.open(user, phone, NOW.plus(Duration.ofHours(1)));
        streams.onSessionsRevoked(SessionsRevokedEvent.allExcept(user, laptop));
        assertThat(streams.openCount(user)).isEqualTo(1);
        streams.onSessionsRevoked(SessionsRevokedEvent.all(user));
        assertThat(streams.openCount(user)).isZero();
    }

    @Test
    void expiredTokenClosesOnHeartbeat() {
        streams.open(user, laptop, NOW.minusSeconds(1));
        streams.open(user, phone, NOW.plus(Duration.ofHours(1)));
        streams.heartbeat();
        assertThat(streams.openCount(user)).isEqualTo(1);
    }
}
