package com.lifepedia.api.retrospective;

import com.lifepedia.api.finance.EntryType;
import com.lifepedia.api.school.SchoolCourse.Status;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Contas do ano direto no banco (só leitura, várias tabelas de módulos), sempre filtradas pela pessoa e agregadas no
 * SQL: nada de carregar os itens na memória. Datas do dia pelo campo de data; instantes pelo fuso do app.
 */
@Component
class RetrospectiveQueries {

    /** Período pedido: dias ({@code from}..{@code to}) e instantes ({@code start} inclusive, {@code end} exclusivo). */
    record Range(UUID userId, LocalDate from, LocalDate to, OffsetDateTime start, OffsetDateTime end, ZoneId zone) {

        static Range of(UUID userId, LocalDate from, LocalDate to, ZoneId zone) {
            return new Range(userId, from, to, from.atStartOfDay(zone).toOffsetDateTime(),
                    to.plusDays(1).atStartOfDay(zone).toOffsetDateTime(), zone);
        }
    }

    /** Soma de uma categoria no ano; {@code occasional} = quantos ocasionais entraram nela. */
    record CategoryTotal(EntryType type, String name, String color, BigDecimal total, long occasional) {
    }

    /** Concluídas por mês (1 a 12) e, delas, as de grupo. */
    record MonthDone(int month, long done, long group, long habitDays) {
    }

    record VehicleSpend(long fuelUps, BigDecimal liters, BigDecimal spent) {
    }

    record SchoolRow(String course, long courses, long passed, long hours, BigDecimal average, BigDecimal index) {
    }

    /** Fixos (com o ajuste de cada mês) + ocasionais pelo {@code month}, como no resumo do financeiro. */
    private static final String FINANCE = """
            with months as (
                select cast(m as date) as m from generate_series(cast(:fromMonth as date), cast(:toMonth as date),
                                                                 interval '1 month') m
            ), items as (
                select t.type, t.category_id, t.amount, 1 as occasional from transactions t
                 where t.user_id = :id and t.month between :fromMonth and :toMonth
                union all
                select r.type, r.category_id, coalesce(a.amount, r.amount), 0 from recurring_entries r
                  join months on months.m >= r.start_month and (r.end_month is null or months.m <= r.end_month)
                  left join recurring_adjustments a on a.recurring_entry_id = r.id and a.month = months.m
                 where r.user_id = :id and r.active
            )
            select i.type, c.name, c.color, sum(i.amount), sum(i.occasional)
              from items i join categories c on c.id = i.category_id and c.user_id = :id
             group by i.type, c.id, c.name, c.color
            """;

    private static final String SCHOOL = """
            select e.course,
                   count(*) filter (where c.period like :prefix),
                   count(*) filter (where c.period like :prefix and c.status in (:passed)),
                   coalesce(sum(c.hours) filter (where c.period like :prefix and c.status in (:passed)), 0),
                   round(sum(c.average * c.hours) filter (where c.period like :prefix and c.status in (:graded)
                           and c.average is not null and c.hours > 0)
                         / nullif(sum(c.hours) filter (where c.period like :prefix and c.status in (:graded)
                           and c.average is not null and c.hours > 0), 0), 2),
                   round(sum(c.average * c.hours) filter (where (c.period is null or c.period <= :last)
                           and c.status in (:graded) and c.average is not null and c.hours > 0)
                         / nullif(sum(c.hours) filter (where (c.period is null or c.period <= :last)
                           and c.status in (:graded) and c.average is not null and c.hours > 0), 0), 2)
              from school_enrollments e join school_courses c on c.enrollment_id = e.id and c.user_id = :id
             where e.user_id = :id
             group by e.id, e.course, e.position
            having count(*) filter (where c.period like :prefix) > 0
             order by 2 desc, e.position
             limit 1
            """;

    /** Km de cada veículo: maior leitura do ano menos a última de antes (ou a menor do ano). */
    private static final String VEHICLE_KM = """
            select coalesce(sum(greatest(k.end_km - k.start_km, 0)), 0) from (
                select (select max(r.km) from vehicle_readings r where r.vehicle_id = v.id
                           and r.read_on between :from and :to) as end_km,
                       coalesce((select r.km from vehicle_readings r where r.vehicle_id = v.id and r.read_on < :from
                                  order by r.read_on desc, r.km desc limit 1),
                                (select min(r.km) from vehicle_readings r where r.vehicle_id = v.id
                                  and r.read_on between :from and :to)) as start_km
                  from vehicles v where v.user_id = :id
            ) k
            """;

    private final JdbcClient jdbc;

    RetrospectiveQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<CategoryTotal> finance(Range range) {
        return jdbc.sql(FINANCE).param("id", range.userId())
                .param("fromMonth", YearMonth.from(range.from()).atDay(1))
                .param("toMonth", YearMonth.from(range.to()).atDay(1))
                .query((rs, n) -> new CategoryTotal(EntryType.valueOf(rs.getString(1)), rs.getString(2), rs.getString(3),
                        rs.getBigDecimal(4), rs.getLong(5)))
                .list();
    }

    List<MonthDone> tasksByMonth(Range range) {
        return jdbc.sql("""
                        select cast(extract(month from o.completed_at at time zone :zone) as int),
                               count(*) filter (where not t.habit),
                               count(*) filter (where t.group_id is not null and not t.habit),
                               count(*) filter (where t.habit)
                          from task_occurrences o join tasks t on t.id = o.task_id
                         where o.completed_by = :id and o.status = 'DONE'
                           and o.completed_at >= :start and o.completed_at < :end
                         group by 1""")
                .param("zone", range.zone().getId()).param("id", range.userId())
                .param("start", range.start()).param("end", range.end())
                .query((rs, n) -> new MonthDone(rs.getInt(1), rs.getLong(2), rs.getLong(3), rs.getLong(4)))
                .list();
    }

    long notesCreated(Range range) {
        return jdbc.sql("""
                        select count(*) from notes
                         where (user_id = :id or created_by = :id) and coalesce(created_by, user_id) = :id
                           and not template and deleted_at is null and created_at >= :start and created_at < :end""")
                .param("id", range.userId()).param("start", range.start()).param("end", range.end())
                .query(Long.class).single();
    }

    /** {@code [presenças, faltas, sem aula]}. */
    long[] attendance(Range range) {
        return jdbc.sql("""
                        select count(*) filter (where m.status = 'PRESENT'), count(*) filter (where m.status = 'ABSENT'),
                               count(*) filter (where m.status = 'CANCELED')
                          from commitment_marks m join commitments c on c.id = m.commitment_id
                         where c.user_id = :id and m.mark_date between :from and :to""")
                .param("id", range.userId()).param("from", range.from()).param("to", range.to())
                .query((rs, n) -> new long[] {rs.getLong(1), rs.getLong(2), rs.getLong(3)})
                .single();
    }

    Optional<SchoolRow> school(Range range) {
        int year = range.from().getYear();
        return jdbc.sql(SCHOOL).param("id", range.userId()).param("prefix", year + ".%").param("last", year + ".9")
                .param("passed", statuses(Status::passed)).param("graded", statuses(Status::graded))
                .query((rs, n) -> new SchoolRow(rs.getString(1), rs.getLong(2), rs.getLong(3), rs.getLong(4),
                        rs.getBigDecimal(5), rs.getBigDecimal(6)))
                .optional();
    }

    /** {@code [respondidas, acertos, discursivas corrigidas, simulados terminados]}. */
    long[] contests(Range range) {
        return jdbc.sql("""
                        select count(*), count(*) filter (where correct),
                               (select count(*) from contest_essays where user_id = :id
                                  and created_at >= :start and created_at < :end),
                               (select count(*) from contest_attempts where user_id = :id
                                  and finished_at >= :start and finished_at < :end)
                          from contest_answers where user_id = :id and created_at >= :start and created_at < :end""")
                .param("id", range.userId()).param("start", range.start()).param("end", range.end())
                .query((rs, n) -> new long[] {rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4)})
                .single();
    }

    long vehicleKm(Range range) {
        return jdbc.sql(VEHICLE_KM).param("id", range.userId()).param("from", range.from()).param("to", range.to())
                .query(Long.class).single();
    }

    /** Abastecimentos, litros e gasto total nos veículos da pessoa. */
    VehicleSpend vehicleExpenses(Range range) {
        return jdbc.sql("""
                        select count(*) filter (where e.kind = 'FUEL'), coalesce(sum(e.liters) filter (where e.kind = 'FUEL'), 0),
                               coalesce(sum(e.amount), 0)
                          from vehicle_expenses e join vehicles v on v.id = e.vehicle_id
                         where v.user_id = :id and e.spent_on between :from and :to""")
                .param("id", range.userId()).param("from", range.from()).param("to", range.to())
                .query((rs, n) -> new VehicleSpend(rs.getLong(1), rs.getBigDecimal(2), rs.getBigDecimal(3)))
                .single();
    }

    /** {@code [entregues no ano, cadastradas no ano]}. */
    long[] deliveries(Range range) {
        return jdbc.sql("""
                        select count(*) filter (where status = 'DELIVERED' and delivered_at >= :start and delivered_at < :end),
                               count(*) filter (where created_at >= :start and created_at < :end)
                          from deliveries where user_id = :id""")
                .param("id", range.userId()).param("start", range.start()).param("end", range.end())
                .query((rs, n) -> new long[] {rs.getLong(1), rs.getLong(2)})
                .single();
    }

    long achievementsUnlocked(Range range) {
        return jdbc.sql("""
                        select count(*) from user_achievements
                         where user_id = :id and unlocked_at >= :start and unlocked_at < :end""")
                .param("id", range.userId()).param("start", range.start()).param("end", range.end())
                .query(Long.class).single();
    }

    /** {@code [grupos em que entrou no ano, grupos hoje, mensagens no ano]}. */
    long[] groups(Range range) {
        return jdbc.sql("""
                        select count(*) filter (where created_at >= :start and created_at < :end), count(*),
                               (select count(*) from group_messages where user_id = :id and deleted_at is null
                                  and created_at >= :start and created_at < :end)
                          from group_members where user_id = :id""")
                .param("id", range.userId()).param("start", range.start()).param("end", range.end())
                .query((rs, n) -> new long[] {rs.getLong(1), rs.getLong(2), rs.getLong(3)})
                .single();
    }

    private static List<String> statuses(Predicate<Status> filter) {
        return Arrays.stream(Status.values()).filter(filter).map(Enum::name).toList();
    }
}
