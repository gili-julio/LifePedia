package com.lifepedia.api.delivery;

import com.lifepedia.api.notification.digest.DigestItem;
import com.lifepedia.api.notification.digest.DigestItem.Kind;
import com.lifepedia.api.notification.digest.DigestRecipient;
import com.lifepedia.api.notification.digest.DigestSection;
import com.lifepedia.api.notification.digest.DigestWindow;
import com.lifepedia.api.notification.digest.SectionSource;
import com.lifepedia.api.user.AppModule;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Resumo: entregas ativas (da pessoa e dos grupos dela, como na tela) com previsão de chegada no período ou, no resumo
 * do dia, com movimento novo nas últimas 24 horas antes do dia. Uma consulta para todas as pessoas.
 */
@Component
public class DeliveryDigestSource extends SectionSource {

    /** Movimento "novo" = até este tempo antes do começo do dia. */
    static final Duration RECENT = Duration.ofHours(24);

    private static final String ACTIVE = """
            select v.user_id, d.id, d.name, d.status, d.estimated_from, coalesce(d.estimated_to, d.estimated_from), d.latest_at
              from deliveries d
              join (select id as delivery_id, user_id from deliveries where user_id in (:ids)
                    union
                    select x.id, m.user_id from deliveries x join group_members m on m.group_id = x.group_id
                     where m.user_id in (:ids)) v on v.delivery_id = d.id
             where d.archived_at is null and d.status not in ('DELIVERED', 'EXPIRED')
               and ((d.estimated_from is not null and d.estimated_from <= :to
                     and coalesce(d.estimated_to, d.estimated_from) >= :from)
                 or d.latest_at >= :since)
            """;

    private final JdbcClient jdbc;

    public DeliveryDigestSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Set<DigestSection> sections() {
        return EnumSet.of(DigestSection.DELIVERIES);
    }

    @Override
    protected Map<UUID, List<DigestItem>> load(Collection<DigestRecipient> recipients) {
        Map<UUID, DigestWindow> windows = new HashMap<>();
        recipients.forEach(r -> windows.put(r.userId(), r.window()));
        OffsetDateTime since = recipients.stream().map(r -> r.window().start()).min(Comparator.naturalOrder()).orElseThrow()
                .minus(RECENT);
        Map<UUID, List<DigestItem>> result = new HashMap<>();
        jdbc.sql(ACTIVE).param("ids", ids(recipients)).param("from", minFrom(recipients)).param("to", maxTo(recipients))
                .param("since", since)
                .query((rs, n) -> {
                    UUID userId = rs.getObject(1, UUID.class);
                    DigestWindow window = windows.get(userId);
                    LocalDate estimatedFrom = rs.getObject(5, LocalDate.class);
                    LocalDate estimatedTo = rs.getObject(6, LocalDate.class);
                    OffsetDateTime latest = rs.getObject(7, OffsetDateTime.class);
                    LocalDate day = null;
                    if (estimatedFrom != null && !estimatedFrom.isAfter(window.to()) && !estimatedTo.isBefore(window.from())) {
                        day = estimatedFrom.isBefore(window.from()) ? window.from() : estimatedFrom;
                    } else if (!window.week() && latest != null && !latest.isBefore(window.start().minus(RECENT))
                            && latest.isBefore(window.end())) {
                        day = window.from();
                    }
                    if (day != null) {
                        result.computeIfAbsent(userId, k -> new ArrayList<>()).add(new DigestItem(DigestSection.DELIVERIES,
                                AppModule.DELIVERIES, Kind.DELIVERY, rs.getObject(2, UUID.class), null, rs.getString(3), day,
                                null, null, rs.getString(4)));
                    }
                    return day;
                })
                .list();
        return result;
    }
}
