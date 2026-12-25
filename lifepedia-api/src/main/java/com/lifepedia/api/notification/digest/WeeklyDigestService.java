package com.lifepedia.api.notification.digest;

import com.lifepedia.api.notification.NotificationPolicy;
import com.lifepedia.api.notification.NotificationService;
import com.lifepedia.api.notification.NotificationSettings;
import com.lifepedia.api.notification.NotificationSettingsRepository;
import com.lifepedia.api.notification.NotificationTimes;
import com.lifepedia.api.notification.NotificationType;
import com.lifepedia.api.notification.digest.DigestAudience.Person;
import com.lifepedia.api.notification.digest.WeekRecapQueries.WeekRecap;
import com.lifepedia.api.user.AppModule;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Resumo da semana (opcional): no dia da semana escolhido, no horário do resumo do dia e no fuso da pessoa, um aviso com
 * a semana que vem (compromissos, vencimentos, provas) e quantas tarefas ela concluiu na que passou. Marca própria em
 * {@code notification_settings.last_weekly_date} (upsert condicional na mesma transação: reinício ou duas instâncias não
 * duplicam). Roda no mesmo job do resumo do dia. Sem nada, não sai. Conta bloqueada não recebe.
 */
@Service
public class WeeklyDigestService {

    private static final String CLAIM = """
            update notification_settings s set last_weekly_date = :day, updated_at = now()
              from users u
             where u.id = s.user_id and u.blocked_at is null and s.user_id in (:ids) and s.weekly_enabled
               and (s.last_weekly_date is null or s.last_weekly_date < :day)
            returning s.user_id""";

    private final NotificationSettingsRepository settings;
    private final List<SectionSource> sources;
    private final WeekRecapQueries recaps;
    private final DigestAudience audience;
    private final NotificationPolicy policy;
    private final NotificationService notifications;
    private final JdbcClient jdbc;
    private final DigestDueQueries dueQueries;

    public WeeklyDigestService(NotificationSettingsRepository settings, List<SectionSource> sources, WeekRecapQueries recaps,
                               DigestAudience audience, NotificationPolicy policy, NotificationService notifications,
                               JdbcClient jdbc, DigestDueQueries dueQueries) {
        this.dueQueries = dueQueries;
        this.settings = settings;
        this.sources = sources;
        this.recaps = recaps;
        this.audience = audience;
        this.policy = policy;
        this.notifications = notifications;
        this.jdbc = jdbc;
    }

    /** Manda os resumos da semana que venceram até {@code now}; devolve quantos saíram. */
    @Transactional
    public int run(Instant now) {
        List<UUID> candidates = dueQueries.weekly(now);
        if (candidates.isEmpty()) return 0;
        Map<LocalDate, List<UUID>> due = new HashMap<>();
        for (NotificationSettings s : settings.findAllById(candidates)) {
            ZonedDateTime slot = NotificationTimes.lastDigestSlot(s.getDigestTime(), policy.zone(s), now);
            if (NotificationTimes.weeklyDue(slot, s.getWeeklyDay(), s.getLastWeeklyDate(), now)) {
                due.computeIfAbsent(slot.toLocalDate(), d -> new ArrayList<>()).add(s.getUserId());
            }
        }
        Map<UUID, LocalDate> claimed = new LinkedHashMap<>();
        due.forEach((day, ids) -> jdbc.sql(CLAIM).param("day", day).param("ids", ids).query(UUID.class).list()
                .forEach(id -> claimed.put(id, day)));
        if (claimed.isEmpty()) return 0;

        Map<UUID, Person> people = audience.load(claimed.keySet());
        List<DigestRecipient> ahead = new ArrayList<>();
        List<DigestRecipient> past = new ArrayList<>();
        claimed.forEach((id, day) -> {
            Person person = people.get(id);
            if (person == null) return;
            ahead.add(person.week(day));
            past.add(person.week(day.minusDays(7)));
        });
        Map<UUID, Map<DigestSection, Integer>> counts = new HashMap<>();
        Map<UUID, Set<AppModule>> modules = new HashMap<>();
        for (SectionSource source : sources) {
            source.items(ahead).forEach((userId, items) -> items.forEach(item -> {
                counts.computeIfAbsent(userId, k -> new EnumMap<>(DigestSection.class)).merge(item.section(), 1, Integer::sum);
                modules.computeIfAbsent(userId, k -> EnumSet.noneOf(AppModule.class)).add(item.module());
            }));
        }
        Map<UUID, WeekRecap> recap = recaps.recap(past);
        Map<UUID, Map<String, String>> dataByUser = new LinkedHashMap<>();
        for (DigestRecipient r : ahead) {
            WeekRecap last = recap.get(r.userId());
            long done = last == null || last.tasksDone() == null ? 0 : last.tasksDone();
            Map<String, String> data = DigestData.week(counts.getOrDefault(r.userId(), Map.of()),
                    modules.getOrDefault(r.userId(), Set.of()), done, r.window().from());
            if (data != null) dataByUser.put(r.userId(), data);
        }
        if (dataByUser.isEmpty()) return 0;
        return notifications.sendDigests(NotificationType.WEEKLY_DIGEST, dataByUser, now).size();
    }
}
