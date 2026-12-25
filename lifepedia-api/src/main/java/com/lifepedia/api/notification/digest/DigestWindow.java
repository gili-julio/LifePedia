package com.lifepedia.api.notification.digest;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Período de um resumo no fuso da pessoa: o dia ({@code week = false}) ou os 7 dias a partir de {@code from}.
 *
 * @param from primeiro dia
 */
public record DigestWindow(LocalDate from, ZoneId zone, boolean week) {

    /** Dias à frente em que um vencimento já entra no resumo do dia. */
    public static final int DUE_AHEAD_DAYS = 3;

    /** Último dia do período. */
    public LocalDate to() {
        return week ? from.plusDays(6) : from;
    }

    /** Último dia para vencimentos (no do dia, hoje e os próximos 3). */
    public LocalDate dueTo() {
        return week ? from.plusDays(6) : from.plusDays(DUE_AHEAD_DAYS);
    }

    /** Começo do período (meia-noite do primeiro dia no fuso). */
    public OffsetDateTime start() {
        return from.atStartOfDay(zone).toOffsetDateTime();
    }

    /** Fim exclusivo do período (meia-noite depois do último dia). */
    public OffsetDateTime end() {
        return to().plusDays(1).atStartOfDay(zone).toOffsetDateTime();
    }

    public boolean includes(LocalDate day) {
        return !day.isBefore(from) && !day.isAfter(to());
    }

    public boolean includesDue(LocalDate day) {
        return !day.isBefore(from) && !day.isAfter(dueTo());
    }
}
