package com.lifepedia.api.notification;

import com.lifepedia.api.notification.digest.DigestSection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Preferências de notificação de uma pessoa; sem linha = padrão (tudo na hora, sem silêncio, resumo às 8h com todas as
 * partes, resumo da semana desligado às segundas).
 */
@Entity
@Table(name = "notification_settings")
public class NotificationSettings {

    public static final LocalTime DEFAULT_QUIET_START = LocalTime.of(22, 0);
    public static final LocalTime DEFAULT_QUIET_END = LocalTime.of(7, 0);
    public static final LocalTime DEFAULT_DIGEST_TIME = LocalTime.of(8, 0);
    public static final DayOfWeek DEFAULT_WEEKLY_DAY = DayOfWeek.MONDAY;

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "quiet_enabled", nullable = false)
    private boolean quietEnabled;

    @Column(name = "quiet_start", nullable = false)
    private LocalTime quietStart = DEFAULT_QUIET_START;

    @Column(name = "quiet_end", nullable = false)
    private LocalTime quietEnd = DEFAULT_QUIET_END;

    @Column(name = "digest_time", nullable = false)
    private LocalTime digestTime = DEFAULT_DIGEST_TIME;

    /** Nulo = fuso do app ({@code TIME_ZONE}). */
    @Column(name = "time_zone", length = 64)
    private String timeZone;

    /** "TIPO:MODO" separados por vírgula, só os que não são {@link NotificationMode#IMMEDIATE}. */
    @Column(nullable = false, length = 2000)
    private String modes = "";

    /** Gravado só pela marca do resumo ({@code DailyDigestService}), nunca pela entidade. */
    @Column(name = "last_digest_date", insertable = false, updatable = false)
    private LocalDate lastDigestDate;

    /** Partes tiradas do resumo do dia (nomes de {@link DigestSection} separados por vírgula; parte nova entra ligada). */
    @Column(name = "digest_off", nullable = false, length = 200)
    private String digestOff = "";

    @Column(name = "weekly_enabled", nullable = false)
    private boolean weeklyEnabled;

    /** Dia ISO do resumo da semana (1 = segunda a 7 = domingo). */
    @Column(name = "weekly_day", nullable = false)
    private short weeklyDay = (short) DEFAULT_WEEKLY_DAY.getValue();

    /** Gravado só pela marca do resumo da semana ({@code WeeklyDigestService}), nunca pela entidade. */
    @Column(name = "last_weekly_date", insertable = false, updatable = false)
    private LocalDate lastWeeklyDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected NotificationSettings() {
    }

    public NotificationSettings(UUID userId) {
        this.userId = userId;
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public void update(boolean quietEnabled, LocalTime quietStart, LocalTime quietEnd, LocalTime digestTime, String timeZone,
                       Map<NotificationType, NotificationMode> modes) {
        this.quietEnabled = quietEnabled;
        this.quietStart = quietStart;
        this.quietEnd = quietEnd;
        this.digestTime = digestTime;
        this.timeZone = timeZone;
        this.modes = modes.entrySet().stream().filter(e -> e.getValue() != NotificationMode.IMMEDIATE)
                .sorted(Map.Entry.comparingByKey())
                .map(e -> e.getKey().name() + ":" + e.getValue().name()).collect(Collectors.joining(","));
    }

    /** Resumo do dia e da semana: partes tiradas e resumo da semana (o cartão "Seu dia" fica no layout do Início). */
    public void updateSummary(Collection<DigestSection> off, boolean weeklyEnabled, DayOfWeek weeklyDay) {
        this.digestOff = off.stream().distinct().sorted().map(Enum::name).collect(Collectors.joining(","));
        this.weeklyEnabled = weeklyEnabled;
        this.weeklyDay = (short) weeklyDay.getValue();
    }

    /** Partes tiradas do resumo do dia (nome desconhecido, de versão antiga, é ignorado). */
    public Set<DigestSection> digestOff() {
        Set<DigestSection> result = EnumSet.noneOf(DigestSection.class);
        if (digestOff.isBlank()) return result;
        Arrays.stream(digestOff.split(",")).map(name -> parse(DigestSection.class, name)).filter(s -> s != null)
                .forEach(result::add);
        return result;
    }

    /** Modo escolhido para o tipo (padrão: na hora). */
    public NotificationMode mode(NotificationType type) {
        return modes().getOrDefault(type, NotificationMode.IMMEDIATE);
    }

    /** Modos gravados (tipo ou modo desconhecido, de versão antiga, é ignorado). */
    public Map<NotificationType, NotificationMode> modes() {
        Map<NotificationType, NotificationMode> result = new EnumMap<>(NotificationType.class);
        if (modes.isBlank()) return result;
        Arrays.stream(modes.split(",")).map(item -> item.split(":")).filter(pair -> pair.length == 2).forEach(pair -> {
            NotificationType type = parse(NotificationType.class, pair[0]);
            NotificationMode mode = parse(NotificationMode.class, pair[1]);
            if (type != null && mode != null) result.put(type, mode);
        });
        return result;
    }

    public UUID getUserId() {
        return userId;
    }

    public boolean isQuietEnabled() {
        return quietEnabled;
    }

    public LocalTime getQuietStart() {
        return quietStart;
    }

    public LocalTime getQuietEnd() {
        return quietEnd;
    }

    public LocalTime getDigestTime() {
        return digestTime;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public LocalDate getLastDigestDate() {
        return lastDigestDate;
    }

    public boolean isWeeklyEnabled() {
        return weeklyEnabled;
    }

    public DayOfWeek getWeeklyDay() {
        return DayOfWeek.of(weeklyDay);
    }

    public LocalDate getLastWeeklyDate() {
        return lastWeeklyDate;
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String name) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
