package com.lifepedia.api.auth;

import java.util.UUID;

/** O Google confirmou ({@code email_verified}) que o e-mail da conta é da pessoa: no login ou ao vincular. */
public record GoogleEmailVerifiedEvent(UUID userId) {
}
