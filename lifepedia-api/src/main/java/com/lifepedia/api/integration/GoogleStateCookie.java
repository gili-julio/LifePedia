package com.lifepedia.api.integration;

import com.lifepedia.api.config.AuthProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Cookie curto com o {@code nonce} do {@code state} do OAuth do Google Agenda: HttpOnly, só no caminho da integração e
 * {@code SameSite=Lax} (a volta do Google é uma navegação de outro site; Strict não chegaria).
 */
@Component
public class GoogleStateCookie {

    public static final String NAME = "lifepedia_google_state";
    private static final String PATH = "/api/integrations/google";
    private static final Duration MAX_AGE = Duration.ofMinutes(10);

    private final AuthProperties properties;

    public GoogleStateCookie(AuthProperties properties) {
        this.properties = properties;
    }

    public ResponseCookie issue(String nonce) {
        return build(nonce, MAX_AGE);
    }

    /** Apaga o cookie (uso único: a volta do Google sempre apaga). */
    public ResponseCookie expired() {
        return build("", Duration.ZERO);
    }

    private ResponseCookie build(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite("Lax")
                .path(PATH)
                .maxAge(maxAge)
                .build();
    }
}
