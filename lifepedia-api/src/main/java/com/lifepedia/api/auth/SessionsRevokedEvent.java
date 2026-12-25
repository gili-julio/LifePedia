package com.lifepedia.api.auth;

import java.util.Objects;
import java.util.UUID;

/**
 * Sessões encerradas: todas ({@code sessionId} e {@code keep} nulos), só uma ({@code sessionId}) ou todas menos uma
 * ({@code keep}, a do aparelho que pediu).
 */
public record SessionsRevokedEvent(UUID userId, UUID sessionId, UUID keep) {

    public static SessionsRevokedEvent all(UUID userId) {
        return new SessionsRevokedEvent(userId, null, null);
    }

    public static SessionsRevokedEvent one(UUID userId, UUID sessionId) {
        return new SessionsRevokedEvent(userId, sessionId, null);
    }

    public static SessionsRevokedEvent allExcept(UUID userId, UUID keep) {
        return new SessionsRevokedEvent(userId, null, keep);
    }

    /** A sessão {@code sid} da pessoa foi encerrada por este evento. */
    public boolean covers(UUID sid) {
        if (sessionId != null) return sessionId.equals(sid);
        return keep == null || !Objects.equals(keep, sid);
    }
}
