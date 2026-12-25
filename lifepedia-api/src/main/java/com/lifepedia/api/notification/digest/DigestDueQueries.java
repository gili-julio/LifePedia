package com.lifepedia.api.notification.digest;

import com.lifepedia.api.notification.NotificationPolicy;
import com.lifepedia.api.notification.NotificationSettings;
import com.lifepedia.api.notification.NotificationTimes;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.core.simple.JdbcClient.StatementSpec;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Quem pode estar na hora do resumo agora: filtro leve em SQL sobre {@code notification_settings} (horário e fuso de cada
 * um, conta sem preferência = 08:00 no fuso do app, conta bloqueada fora, nada no dia do cadastro), com uma folga de 1 h
 * por causa do horário de verão. O "está na hora" exato continua em {@link NotificationTimes}. Sem ninguém na janela, o
 * job não chama as fontes. Por rodada do job: uma consulta dos fusos (compartilhada entre o diário e o semanal, mesmo
 * {@code now}) + uma de cada resumo. SQL montado só com trechos fixos e parâmetros nomeados (nada vindo de fora no texto).
 */
@Component
public class DigestDueQueries {

    private static final Duration SLACK = Duration.ofHours(1);
    private static final String ZONE = "coalesce(s.time_zone, :appZone)";

    private final JdbcClient jdbc;
    private final NotificationPolicy policy;
    private volatile Zones lastZones;

    public DigestDueQueries(JdbcClient jdbc, NotificationPolicy policy) {
        this.jdbc = jdbc;
        this.policy = policy;
    }

    /** Pessoas cujo resumo do dia pode ter vencido até {@code now} e ainda não saiu. */
    public List<UUID> daily(Instant now) {
        return query(now, """
                select u.id from users u left join notification_settings s on s.user_id = u.id
                 where u.blocked_at is null and (""", """
                (coalesce(s.digest_time, :defaultTime) between :f%1$s and :t%1$s
                 and (u.created_at at time zone :zi%2$s)::date < :d%1$s
                 and (s.last_digest_date is null or s.last_digest_date < :d%1$s))""");
    }

    /** Pessoas com o resumo da semana ligado cujo dia e horário podem ter chegado até {@code now}. */
    public List<UUID> weekly(Instant now) {
        return query(now, """
                select s.user_id from notification_settings s join users u on u.id = s.user_id
                 where u.blocked_at is null and s.weekly_enabled and (""", """
                (s.digest_time between :f%1$s and :t%1$s and s.weekly_day = :w%1$s
                 and (u.created_at at time zone :zi%2$s)::date < :d%1$s
                 and (s.last_weekly_date is null or s.last_weekly_date < :d%1$s))""");
    }

    private List<UUID> query(Instant now, String head, String window) {
        Map<ZoneId, List<String>> zones = zones(now);
        StringBuilder sql = new StringBuilder(head);
        Map<String, Object> params = new HashMap<>();
        params.put("appZone", policy.zone((String) null).getId());
        params.put("defaultTime", NotificationSettings.DEFAULT_DIGEST_TIME);
        int z = 0;
        int w = 0;
        for (Map.Entry<ZoneId, List<String>> zone : zones.entrySet()) {
            sql.append(z == 0 ? "" : " or ").append('(').append(ZONE).append(" in (:z").append(z).append(") and (");
            params.put("z" + z, zone.getValue());
            params.put("zi" + z, zone.getKey().getId());
            List<Window> windows = windows(zone.getKey(), now);
            for (int i = 0; i < windows.size(); i++) {
                Window win = windows.get(i);
                sql.append(i == 0 ? "" : " or ").append(window.formatted(w, z));
                params.put("f" + w, win.from());
                params.put("t" + w, win.to());
                params.put("d" + w, win.day());
                params.put("w" + w, (short) win.day().getDayOfWeek().getValue());
                w++;
            }
            sql.append("))");
            z++;
        }
        sql.append(')');
        StatementSpec statement = jdbc.sql(sql.toString());
        for (Map.Entry<String, Object> param : params.entrySet()) {
            if (sql.indexOf(":" + param.getKey()) >= 0) statement = statement.param(param.getKey(), param.getValue());
        }
        return statement.query(UUID.class).list();
    }

    /** Fusos gravados agrupados pelo fuso que vale, lidos uma vez por {@code now} (rodada do job). */
    private Map<ZoneId, List<String>> zones(Instant now) {
        Zones cached = lastZones;
        if (cached != null && cached.at().equals(now)) return cached.zones();
        Map<ZoneId, List<String>> zones = loadZones();
        lastZones = new Zones(now, zones);
        return zones;
    }

    /** Fusos gravados agrupados pelo fuso que vale (inválido = o do app; o do app sempre presente, para quem não tem fuso). */
    private Map<ZoneId, List<String>> loadZones() {
        ZoneId app = policy.zone((String) null);
        Map<ZoneId, List<String>> zones = new LinkedHashMap<>();
        zones.put(app, new ArrayList<>(List.of(app.getId())));
        for (String raw : jdbc.sql("select distinct time_zone from notification_settings where time_zone is not null")
                .query(String.class).list()) {
            ZoneId zone = policy.zone(raw);
            List<String> group = zones.computeIfAbsent(zone, k -> new ArrayList<>());
            if (!group.contains(raw)) group.add(raw);
        }
        return zones;
    }

    /** Horários locais (com o dia) em que um resumo devido agora pode ter caído: de {@code now} menos a tolerância até agora. */
    private static List<Window> windows(ZoneId zone, Instant now) {
        ZonedDateTime end = now.atZone(zone);
        ZonedDateTime start = now.minus(NotificationTimes.DIGEST_CATCH_UP).minus(SLACK).atZone(zone);
        if (start.toLocalDate().equals(end.toLocalDate())) {
            return List.of(new Window(end.toLocalDate(), start.toLocalTime(), end.toLocalTime()));
        }
        return List.of(new Window(start.toLocalDate(), start.toLocalTime(), LocalTime.MAX),
                new Window(end.toLocalDate(), LocalTime.MIN, end.toLocalTime()));
    }

    private record Window(LocalDate day, LocalTime from, LocalTime to) {
    }

    private record Zones(Instant at, Map<ZoneId, List<String>> zones) {
    }
}
