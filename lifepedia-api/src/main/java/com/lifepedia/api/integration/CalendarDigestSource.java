package com.lifepedia.api.integration;

import com.lifepedia.api.notification.digest.DigestItem;
import com.lifepedia.api.notification.digest.DigestItem.Kind;
import com.lifepedia.api.notification.digest.DigestRecipient;
import com.lifepedia.api.notification.digest.DigestSection;
import com.lifepedia.api.notification.digest.DigestWindow;
import com.lifepedia.api.notification.digest.SectionSource;
import com.lifepedia.api.user.AppModule;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Resumo: eventos da agenda conectada (Google) da própria pessoa no período, numa consulta para todas. */
@Component
public class CalendarDigestSource extends SectionSource {

    private final JdbcClient jdbc;

    public CalendarDigestSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Set<DigestSection> sections() {
        return EnumSet.of(DigestSection.EVENTS);
    }

    @Override
    protected Map<UUID, List<DigestItem>> load(Collection<DigestRecipient> recipients) {
        OffsetDateTime start = recipients.stream().map(r -> r.window().start()).min(Comparator.naturalOrder()).orElseThrow();
        OffsetDateTime end = recipients.stream().map(r -> r.window().end()).max(Comparator.naturalOrder()).orElseThrow();
        Map<UUID, DigestWindow> windows = new HashMap<>();
        recipients.forEach(r -> windows.put(r.userId(), r.window()));
        List<Event> events = jdbc.sql("""
                        select user_id, id, title, starts_at, ends_at, all_day from calendar_events
                         where user_id in (:ids) and starts_at < :end and ends_at > :start""")
                .param("ids", ids(recipients)).param("start", start).param("end", end)
                .query((rs, n) -> new Event(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3),
                        rs.getObject(4, OffsetDateTime.class), rs.getObject(5, OffsetDateTime.class), rs.getBoolean(6)))
                .list();
        Map<UUID, List<DigestItem>> result = new HashMap<>();
        for (Event e : events) {
            DigestWindow window = windows.get(e.userId());
            if (!e.startsAt().isBefore(window.end()) || !e.endsAt().isAfter(window.start())) continue;
            ZonedDateTime local = e.startsAt().atZoneSameInstant(window.zone());
            boolean before = local.toLocalDate().isBefore(window.from());
            LocalDate day = before ? window.from() : local.toLocalDate();
            result.computeIfAbsent(e.userId(), k -> new ArrayList<>()).add(new DigestItem(DigestSection.EVENTS, AppModule.AGENDA,
                    Kind.EVENT, e.id(), null, e.title(), day, e.allDay() || before ? null : local.toLocalTime(), null, null));
        }
        return result;
    }

    private record Event(UUID userId, UUID id, String title, OffsetDateTime startsAt, OffsetDateTime endsAt, boolean allDay) {
    }
}
