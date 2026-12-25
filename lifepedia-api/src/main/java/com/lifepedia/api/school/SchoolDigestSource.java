package com.lifepedia.api.school;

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
 * Resumo: provas e entregas da Escola com prazo no período, ainda sem nota e não entregues, numa consulta para todas as
 * pessoas. Fora: as que viraram tarefa (a tarefa já aparece e é ela que diz se foi entregue). As aulas vêm dos
 * compromissos ligados à matéria ({@code attendance/CommitmentDigestSource}).
 */
@Component
public class SchoolDigestSource extends SectionSource {

    private static final String PENDING = """
            select a.user_id, a.id, a.course_id, a.title, a.kind, a.due_date, a.due_time, c.name
              from school_assessments a join school_courses c on c.id = a.course_id and c.user_id = a.user_id
             where a.due_date between :from and :to and a.grade is null and a.done_at is null and a.task_id is null
            """;

    private final JdbcClient jdbc;

    public SchoolDigestSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Set<DigestSection> sections() {
        return EnumSet.of(DigestSection.SCHOOL);
    }

    @Override
    protected Map<UUID, List<DigestItem>> load(Collection<DigestRecipient> recipients) {
        List<Row> rows = jdbc.sql(PENDING + " and a.user_id in (:ids)").param("ids", ids(recipients))
                .param("from", minFrom(recipients)).param("to", maxTo(recipients))
                .query((rs, n) -> new Row(rs.getObject(1, UUID.class), new DigestItem(DigestSection.SCHOOL, AppModule.SCHOOL,
                        Kind.ASSESSMENT, rs.getObject(2, UUID.class), rs.getObject(3, UUID.class),
                        rs.getString(4) + " (" + rs.getString(8) + ")", rs.getObject(6, LocalDate.class),
                        rs.getObject(7, LocalTime.class), null, rs.getString(5))))
                .list();
        return group(rows, recipients, false);
    }
}
