package com.lifepedia.api.notification.digest;

import com.lifepedia.api.finance.EntryType;
import com.lifepedia.api.finance.category.InvestmentCategories;
import com.lifepedia.api.user.AppModule;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * A semana que passou, em lote: consultas agregadas no SQL com {@code user_id in (:ids)}, uma por bloco e por período
 * distinto (pessoas com o mesmo fuso e o mesmo dia; na prática uma ou duas). Só dados da própria pessoa; bloco de
 * módulo escondido fica nulo e nem é consultado.
 */
@Component
public class WeekRecapQueries {

    /** Notas criadas pela pessoa (pessoais e as que ela criou nos grupos), como na retrospectiva. */
    private static final String NOTES = """
            select coalesce(created_by, user_id), count(*) from notes
             where coalesce(created_by, user_id) in (:ids)
               and not template and deleted_at is null and created_at >= :start and created_at < :end
             group by 1""";

    private final JdbcClient jdbc;

    public WeekRecapQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Números da semana que passou (nulo = módulo escondido).
     *
     * @param tasksDone    tarefas concluídas pela pessoa (sem hábitos)
     * @param habitsDone   dias de hábito feitos
     * @param notesCreated notas criadas
     * @param questions    questões de Concursos respondidas
     * @param correct      acertos entre elas
     * @param spent        gastos ocasionais pela data da compra na semana (sem investimento)
     * @param monthSpent   gastos ocasionais do mês do último dia da semana, até ele
     */
    public record WeekRecap(LocalDate from, LocalDate to, Long tasksDone, Long habitsDone, Long notesCreated, Long questions,
                            Long correct, BigDecimal spent, BigDecimal monthSpent) {
    }

    /** Números de cada pessoa no período dela ({@code window} de 7 dias). */
    public Map<UUID, WeekRecap> recap(Collection<DigestRecipient> recipients) {
        Map<UUID, WeekRecap> result = new HashMap<>();
        Map<DigestWindow, List<DigestRecipient>> byWindow = recipients.stream()
                .collect(Collectors.groupingBy(DigestRecipient::window, LinkedHashMap::new, Collectors.toList()));
        byWindow.forEach((window, people) -> {
            Map<UUID, long[]> tasks = tasks(window, with(people, AppModule.TASKS));
            Map<UUID, Long> notes = counts(NOTES, window, with(people, AppModule.NOTES));
            Map<UUID, long[]> contests = contests(window, with(people, AppModule.SCHOOL));
            Map<UUID, BigDecimal[]> spending = spending(window, with(people, AppModule.FINANCE));
            for (DigestRecipient r : people) {
                UUID id = r.userId();
                long[] t = r.hidden().contains(AppModule.TASKS) ? null : tasks.getOrDefault(id, new long[2]);
                long[] c = r.hidden().contains(AppModule.SCHOOL) ? null : contests.getOrDefault(id, new long[2]);
                BigDecimal[] s = r.hidden().contains(AppModule.FINANCE) ? null
                        : spending.getOrDefault(id, new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
                result.put(id, new WeekRecap(window.from(), window.to(), t == null ? null : t[0], t == null ? null : t[1],
                        r.hidden().contains(AppModule.NOTES) ? null : notes.getOrDefault(id, 0L),
                        c == null ? null : c[0], c == null ? null : c[1], s == null ? null : s[0], s == null ? null : s[1]));
            }
        });
        return result;
    }

    private Map<UUID, long[]> tasks(DigestWindow window, List<UUID> ids) {
        Map<UUID, long[]> result = new HashMap<>();
        if (ids.isEmpty()) return result;
        jdbc.sql("""
                        select o.completed_by, count(*) filter (where not t.habit), count(*) filter (where t.habit)
                          from task_occurrences o join tasks t on t.id = o.task_id
                         where o.completed_by in (:ids) and o.status = 'DONE'
                           and o.completed_at >= :start and o.completed_at < :end
                         group by o.completed_by""")
                .param("ids", ids).param("start", window.start()).param("end", window.end())
                .query((rs, n) -> result.put(rs.getObject(1, UUID.class), new long[] {rs.getLong(2), rs.getLong(3)}))
                .list();
        return result;
    }

    private Map<UUID, long[]> contests(DigestWindow window, List<UUID> ids) {
        Map<UUID, long[]> result = new HashMap<>();
        if (ids.isEmpty()) return result;
        jdbc.sql("""
                        select user_id, count(*), count(*) filter (where correct) from contest_answers
                         where user_id in (:ids) and created_at >= :start and created_at < :end
                         group by user_id""")
                .param("ids", ids).param("start", window.start()).param("end", window.end())
                .query((rs, n) -> result.put(rs.getObject(1, UUID.class), new long[] {rs.getLong(2), rs.getLong(3)}))
                .list();
        return result;
    }

    /** {@code [semana, mês até o fim da semana]} por pessoa, sem as categorias de investimento. */
    private Map<UUID, BigDecimal[]> spending(DigestWindow window, List<UUID> ids) {
        Map<UUID, BigDecimal[]> result = new HashMap<>();
        if (ids.isEmpty()) return result;
        LocalDate monthStart = window.to().withDayOfMonth(1);
        jdbc.sql("""
                        select t.user_id, c.name,
                               coalesce(sum(t.amount) filter (where t.date between :from and :to), 0),
                               coalesce(sum(t.amount) filter (where t.date >= :month), 0)
                          from transactions t join categories c on c.id = t.category_id and c.user_id = t.user_id
                         where t.user_id in (:ids) and t.type = 'EXPENSE' and t.date between least(:from, :month) and :to
                         group by t.user_id, c.name""")
                .param("ids", ids).param("from", window.from()).param("to", window.to()).param("month", monthStart)
                .query((rs, n) -> {
                    if (InvestmentCategories.isInvestment(EntryType.EXPENSE, rs.getString(2))) return null;
                    BigDecimal[] sums = result.computeIfAbsent(rs.getObject(1, UUID.class),
                            k -> new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
                    sums[0] = sums[0].add(rs.getBigDecimal(3));
                    sums[1] = sums[1].add(rs.getBigDecimal(4));
                    return null;
                })
                .list();
        return result;
    }

    private Map<UUID, Long> counts(String sql, DigestWindow window, List<UUID> ids) {
        Map<UUID, Long> result = new HashMap<>();
        if (ids.isEmpty()) return result;
        jdbc.sql(sql).param("ids", ids).param("start", window.start()).param("end", window.end())
                .query((rs, n) -> result.put(rs.getObject(1, UUID.class), rs.getLong(2)))
                .list();
        return result;
    }

    private static List<UUID> with(List<DigestRecipient> people, AppModule module) {
        return people.stream().filter(r -> !r.hidden().contains(module)).map(DigestRecipient::userId).toList();
    }
}
