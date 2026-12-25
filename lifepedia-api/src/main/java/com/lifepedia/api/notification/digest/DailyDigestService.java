package com.lifepedia.api.notification.digest;

import com.lifepedia.api.notification.NotificationPolicy;
import com.lifepedia.api.notification.NotificationService;
import com.lifepedia.api.notification.NotificationSettings;
import com.lifepedia.api.notification.NotificationSettingsRepository;
import com.lifepedia.api.notification.NotificationTimes;
import com.lifepedia.api.notification.NotificationType;
import com.lifepedia.api.notification.digest.DigestAudience.Person;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Resumo do dia: um aviso por pessoa no horário dela (fuso dela), juntando os avisos guardados e as partes do dia das
 * fontes ({@link DigestSource}), com as partes que a pessoa tirou e os módulos escondidos fora. Sem nada, não sai. A
 * marca {@code notification_settings.last_digest_date} é gravada com um upsert condicional na mesma transação do
 * resumo, então reinício da API ou duas instâncias não duplicam. Conta bloqueada não recebe (e a excluída some com a
 * cascata). A cada minuto, {@link DigestDueQueries} acha em SQL quem está perto do horário (três consultas leves,
 * somando o resumo da semana); sem ninguém, as fontes nem rodam. Com alguém, o "está na hora" exato é conferido em
 * memória e as fontes buscam só essas pessoas, em lote.
 */
@Service
public class DailyDigestService {

    private static final String CLAIM = """
            insert into notification_settings (user_id, last_digest_date)
            select u.id, :day from users u where u.id in (:ids) and u.blocked_at is null
            on conflict (user_id) do update set last_digest_date = excluded.last_digest_date, updated_at = now()
            where notification_settings.last_digest_date is null
               or notification_settings.last_digest_date < excluded.last_digest_date
            returning user_id""";

    private final List<DigestSource> sources;
    private final NotificationSettingsRepository settings;
    private final NotificationPolicy policy;
    private final NotificationService notifications;
    private final DigestAudience audience;
    private final JdbcClient jdbc;
    private final DigestDueQueries dueQueries;

    public DailyDigestService(List<DigestSource> sources, NotificationSettingsRepository settings, NotificationPolicy policy,
                              NotificationService notifications, DigestAudience audience, JdbcClient jdbc,
                              DigestDueQueries dueQueries) {
        this.dueQueries = dueQueries;
        this.sources = sources;
        this.settings = settings;
        this.policy = policy;
        this.notifications = notifications;
        this.audience = audience;
        this.jdbc = jdbc;
    }

    /** Manda os resumos que venceram até {@code now}; devolve quantos saíram. */
    @Transactional
    public int run(Instant now) {
        List<UUID> candidates = dueQueries.daily(now);
        if (candidates.isEmpty()) return 0;
        Map<UUID, LocalDate> claimed = claim(due(candidates, now));
        if (claimed.isEmpty()) return 0;

        Map<UUID, Person> people = audience.load(claimed.keySet());
        Map<UUID, DigestRecipient> recipients = new LinkedHashMap<>();
        claimed.forEach((id, day) -> {
            Person person = people.get(id);
            if (person != null) recipients.put(id, person.day(day));
        });
        Map<DigestSource, Map<UUID, DigestPart>> partsBySource = new LinkedHashMap<>();
        sources.forEach(source -> partsBySource.put(source, source.collect(recipients)));
        Map<UUID, Map<String, String>> dataByUser = new LinkedHashMap<>();
        for (UUID userId : recipients.keySet()) {
            List<DigestPart> parts = partsBySource.values().stream().map(p -> p.get(userId)).filter(p -> p != null).toList();
            Map<String, String> data = DigestData.of(parts, claimed.get(userId));
            if (data != null) dataByUser.put(userId, data);
        }
        if (dataByUser.isEmpty()) return 0;
        Map<UUID, UUID> digests = notifications.sendDigests(NotificationType.DAILY_DIGEST, dataByUser, now);
        partsBySource.forEach((source, parts) -> source.attach(digests, parts));
        return digests.size();
    }

    /** Pessoas cujo horário do resumo passou (dentro da tolerância) e ainda não receberam, por dia do resumo. */
    private Map<LocalDate, List<UUID>> due(Collection<UUID> candidates, Instant now) {
        Map<UUID, NotificationSettings> byUser = settings.findAllById(candidates).stream()
                .collect(Collectors.toMap(NotificationSettings::getUserId, Function.identity()));
        Map<LocalDate, List<UUID>> due = new HashMap<>();
        for (UUID userId : candidates) {
            NotificationSettings s = byUser.get(userId);
            LocalTime at = s == null ? NotificationSettings.DEFAULT_DIGEST_TIME : s.getDigestTime();
            ZonedDateTime slot = NotificationTimes.lastDigestSlot(at, policy.zone(s), now);
            if (NotificationTimes.digestDue(slot, s == null ? null : s.getLastDigestDate(), now)) {
                due.computeIfAbsent(slot.toLocalDate(), d -> new ArrayList<>()).add(userId);
            }
        }
        return due;
    }

    /** Grava a marca do dia; só volta (com o dia do resumo) quem ainda não tinha o resumo desse dia e não está bloqueado. */
    private Map<UUID, LocalDate> claim(Map<LocalDate, List<UUID>> due) {
        Map<UUID, LocalDate> claimed = new LinkedHashMap<>();
        due.forEach((day, ids) -> jdbc.sql(CLAIM).param("day", day).param("ids", ids).query(UUID.class).list()
                .forEach(id -> claimed.put(id, day)));
        return claimed;
    }
}
