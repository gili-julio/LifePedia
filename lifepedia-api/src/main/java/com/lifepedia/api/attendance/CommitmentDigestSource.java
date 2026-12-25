package com.lifepedia.api.attendance;

import com.lifepedia.api.notification.digest.DigestItem;
import com.lifepedia.api.notification.digest.DigestItem.Kind;
import com.lifepedia.api.notification.digest.DigestRecipient;
import com.lifepedia.api.notification.digest.DigestSection;
import com.lifepedia.api.notification.digest.SectionSource;
import com.lifepedia.api.user.AppModule;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Resumo: dias dos compromissos da Frequência no período (pela regra, sem os marcados "sem aula"), numa consulta para
 * todas as pessoas. Compromisso de matéria da Escola vira aula (parte e módulo da Escola). Fora: os ligados a uma tarefa
 * (a tarefa já aparece).
 */
@Component
public class CommitmentDigestSource extends SectionSource {

    /** Dias de cada compromisso no período, com a matéria da Escola ligada (se houver). */
    private static final String DAYS = """
            select c.user_id, c.id, c.name, c.start_time, cast(g.d as date), s.id
              from commitments c
              join generate_series(cast(:from as date), cast(:to as date), interval '1 day') g(d)
                on cast(extract(isodow from g.d) as int) = any(c.weekdays)
               and cast(g.d as date) >= c.start_date and (c.end_date is null or cast(g.d as date) <= c.end_date)
              left join school_courses s on s.commitment_id = c.id and s.user_id = c.user_id
             where c.user_id in (:ids) and c.task_id is null
               and not exists (select 1 from commitment_marks m where m.commitment_id = c.id
                                  and m.mark_date = cast(g.d as date) and m.status = 'CANCELED')
            """;

    private final JdbcClient jdbc;

    public CommitmentDigestSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Set<DigestSection> sections() {
        return EnumSet.of(DigestSection.EVENTS, DigestSection.SCHOOL);
    }

    @Override
    protected Map<UUID, List<DigestItem>> load(Collection<DigestRecipient> recipients) {
        List<Row> rows = jdbc.sql(DAYS).param("ids", ids(recipients))
                .param("from", minFrom(recipients)).param("to", maxTo(recipients))
                .query((rs, n) -> {
                    UUID course = rs.getObject(6, UUID.class);
                    boolean school = course != null;
                    DigestItem item = new DigestItem(school ? DigestSection.SCHOOL : DigestSection.EVENTS,
                            school ? AppModule.SCHOOL : AppModule.ATTENDANCE, school ? Kind.CLASS : Kind.COMMITMENT,
                            rs.getObject(2, UUID.class), course, rs.getString(3), rs.getObject(5, LocalDate.class),
                            rs.getObject(4, LocalTime.class), null, null);
                    return new Row(rs.getObject(1, UUID.class), item);
                })
                .list();
        return group(rows, recipients, false);
    }
}
