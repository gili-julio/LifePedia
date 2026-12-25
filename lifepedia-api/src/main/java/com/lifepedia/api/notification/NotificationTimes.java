package com.lifepedia.api.notification;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Contas de horário no fuso da pessoa: silêncio (pode atravessar a meia-noite), horário do resumo do dia e da semana. */
public final class NotificationTimes {

    /** Até quanto tempo depois do horário o resumo ainda sai (API parada); depois disso fica para o dia seguinte. */
    public static final Duration DIGEST_CATCH_UP = Duration.ofHours(3);

    private NotificationTimes() {
    }

    /**
     * Fim do silêncio quando {@code now} cai dentro dele; nulo fora. A janela é [{@code start}, {@code end}) e, com
     * {@code start} depois de {@code end}, atravessa a meia-noite (ex.: 22:00 às 07:00).
     */
    public static Instant quietUntil(LocalTime start, LocalTime end, ZoneId zone, Instant now) {
        ZonedDateTime local = now.atZone(zone);
        LocalTime time = local.toLocalTime();
        boolean crossesMidnight = start.isAfter(end);
        boolean inside = crossesMidnight ? !time.isBefore(start) || time.isBefore(end)
                : !time.isBefore(start) && time.isBefore(end);
        if (!inside) return null;
        LocalDate endDay = crossesMidnight && !time.isBefore(start) ? local.toLocalDate().plusDays(1) : local.toLocalDate();
        return endDay.atTime(end).atZone(zone).toInstant();
    }

    /** Horário do resumo mais recente até {@code now} (hoje ou ontem). */
    public static ZonedDateTime lastDigestSlot(LocalTime at, ZoneId zone, Instant now) {
        ZonedDateTime local = now.atZone(zone);
        ZonedDateTime today = local.toLocalDate().atTime(at).atZone(zone);
        return today.isAfter(local) ? local.toLocalDate().minusDays(1).atTime(at).atZone(zone) : today;
    }

    /** Se o resumo do horário mais recente ainda deve sair (dentro da tolerância e ainda não enviado). */
    public static boolean digestDue(ZonedDateTime slot, LocalDate lastDigest, Instant now) {
        return !slot.toInstant().plus(DIGEST_CATCH_UP).isBefore(now)
                && (lastDigest == null || lastDigest.isBefore(slot.toLocalDate()));
    }

    /** Se o resumo da semana sai no horário mais recente: é o dia da semana escolhido e ainda não saiu nesse dia. */
    public static boolean weeklyDue(ZonedDateTime slot, DayOfWeek day, LocalDate lastWeekly, Instant now) {
        return slot.getDayOfWeek() == day && digestDue(slot, lastWeekly, now);
    }

    /** Próximo resumo da semana: o próximo {@code day} no horário do resumo (o de hoje, se ainda vai sair). */
    public static ZonedDateTime nextWeekly(LocalTime at, ZoneId zone, DayOfWeek day, LocalDate lastWeekly, Instant now) {
        ZonedDateTime slot = lastDigestSlot(at, zone, now);
        if (weeklyDue(slot, day, lastWeekly, now)) return slot;
        LocalDate next = slot.toLocalDate().plusDays(1);
        while (next.getDayOfWeek() != day || (lastWeekly != null && !next.isAfter(lastWeekly))) next = next.plusDays(1);
        return next.atTime(at).atZone(zone);
    }

    /** Próximo resumo: o horário mais recente se ainda vai sair, senão o do dia seguinte (nunca num dia que já teve resumo). */
    public static ZonedDateTime nextDigest(LocalTime at, ZoneId zone, LocalDate lastDigest, Instant now) {
        ZonedDateTime slot = lastDigestSlot(at, zone, now);
        if (digestDue(slot, lastDigest, now)) return slot;
        LocalDate day = slot.toLocalDate().plusDays(1);
        if (lastDigest != null && !day.isAfter(lastDigest)) day = lastDigest.plusDays(1);
        return day.atTime(at).atZone(zone);
    }
}
