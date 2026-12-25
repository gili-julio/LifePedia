package com.lifepedia.api.retrospective;

import com.lifepedia.api.finance.EntryType;
import com.lifepedia.api.finance.category.InvestmentCategories;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Achievements;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Attendance;
import com.lifepedia.api.retrospective.RetrospectiveDtos.CategoryShare;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Contests;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Deliveries;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Finance;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Groups;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Habit;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Notes;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Retrospective;
import com.lifepedia.api.retrospective.RetrospectiveDtos.School;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Tasks;
import com.lifepedia.api.retrospective.RetrospectiveDtos.Vehicles;
import com.lifepedia.api.retrospective.RetrospectiveQueries.CategoryTotal;
import com.lifepedia.api.retrospective.RetrospectiveQueries.MonthDone;
import com.lifepedia.api.retrospective.RetrospectiveQueries.Range;
import com.lifepedia.api.retrospective.RetrospectiveQueries.VehicleSpend;
import com.lifepedia.api.shared.BusinessException;
import com.lifepedia.api.shared.NotFoundException;
import com.lifepedia.api.task.TaskAgendaService;
import com.lifepedia.api.task.TaskAgendaService.BestHabit;
import com.lifepedia.api.user.AppModule;
import com.lifepedia.api.user.User;
import com.lifepedia.api.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Retrospectiva do ano: números da pessoa em cada módulo que ela usa e não escondeu. Ano válido = do cadastro da conta
 * até o atual; o ano corrente conta até hoje (fuso do app).
 */
@Service
public class RetrospectiveService {

    static final int TOP_CATEGORIES = 5;

    private final RetrospectiveQueries queries;
    private final TaskAgendaService agenda;
    private final UserRepository users;
    private final Clock clock;

    public RetrospectiveService(RetrospectiveQueries queries, TaskAgendaService agenda, UserRepository users, Clock clock) {
        this.queries = queries;
        this.agenda = agenda;
        this.users = users;
        this.clock = clock;
    }

    /** Ano padrão: em janeiro, o ano que acabou (se a conta já existia); senão o atual. */
    @Transactional(readOnly = true)
    public Retrospective current(UUID userId) {
        User user = user(userId);
        LocalDate today = LocalDate.now(clock);
        int year = today.getMonth() == Month.JANUARY && today.getYear() - 1 >= firstYear(user) ? today.getYear() - 1 : today.getYear();
        return build(user, year, today);
    }

    @Transactional(readOnly = true)
    public Retrospective of(UUID userId, int year) {
        User user = user(userId);
        LocalDate today = LocalDate.now(clock);
        int first = firstYear(user);
        if (year < first || year > today.getYear()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, first == today.getYear()
                    ? "A retrospectiva só existe para " + first + "."
                    : "Escolha um ano entre " + first + " e " + today.getYear() + ".");
        }
        return build(user, year, today);
    }

    private Retrospective build(User user, int year, LocalDate today) {
        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate last = LocalDate.of(year, 12, 31);
        LocalDate to = last.isAfter(today) ? today : last;
        Range range = Range.of(user.getId(), from, to, clock.getZone());
        Set<AppModule> hidden = Set.copyOf(user.hiddenModules());
        List<Integer> years = IntStream.iterate(today.getYear(), y -> y >= firstYear(user), y -> y - 1).boxed().toList();
        return new Retrospective(year, years, from, to, last.isBefore(today),
                hidden.contains(AppModule.FINANCE) ? null : finance(range),
                hidden.contains(AppModule.TASKS) ? null : tasks(range),
                hidden.contains(AppModule.NOTES) ? null : notes(range),
                hidden.contains(AppModule.ATTENDANCE) ? null : attendance(range),
                hidden.contains(AppModule.SCHOOL) ? null : school(range),
                hidden.contains(AppModule.SCHOOL) ? null : contests(range),
                hidden.contains(AppModule.VEHICLES) ? null : vehicles(range),
                hidden.contains(AppModule.DELIVERIES) ? null : deliveries(range),
                hidden.contains(AppModule.FRIENDS) ? null : achievements(range),
                hidden.contains(AppModule.GROUPS) ? null : groups(range));
    }

    private Finance finance(Range range) {
        List<CategoryTotal> rows = queries.finance(range);
        if (rows.isEmpty()) return null;
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        BigDecimal invested = BigDecimal.ZERO;
        long entries = 0;
        List<CategoryTotal> spending = new ArrayList<>();
        for (CategoryTotal row : rows) {
            entries += row.occasional();
            if (row.type() == EntryType.INCOME) {
                income = income.add(row.total());
            } else if (InvestmentCategories.isInvestment(row.type(), row.name())) {
                invested = invested.add(row.total());
            } else {
                expense = expense.add(row.total());
                spending.add(row);
            }
        }
        BigDecimal spent = expense;
        List<CategoryShare> categories = spending.stream()
                .sorted(Comparator.comparing(CategoryTotal::total).reversed().thenComparing(CategoryTotal::name))
                .limit(TOP_CATEGORIES)
                .map(c -> new CategoryShare(c.name(), c.color(), c.total(), percent(c.total(), spent)))
                .toList();
        BigDecimal balance = income.subtract(expense).subtract(invested);
        Integer saved = income.signum() > 0 ? percent(balance, income) : null;
        return new Finance(income, expense, invested, balance, saved, (int) entries, categories);
    }

    private Tasks tasks(Range range) {
        long[] byMonth = new long[12];
        long done = 0;
        long group = 0;
        long habitDays = 0;
        for (MonthDone row : queries.tasksByMonth(range)) {
            byMonth[row.month() - 1] = row.done();
            done += row.done();
            group += row.group();
            habitDays += row.habitDays();
        }
        BestHabit best = agenda.bestHabit(range.userId(), range.from(), range.to()).orElse(null);
        if (done == 0 && habitDays == 0 && best == null) return null;
        String bestMonth = null;
        if (done > 0) {
            int top = 0;
            for (int m = 1; m < 12; m++) if (byMonth[m] > byMonth[top]) top = m;
            bestMonth = YearMonth.of(range.from().getYear(), top + 1).toString();
        }
        return new Tasks(done, group, habitDays, IntStream.range(0, 12).mapToObj(m -> byMonth[m]).toList(), bestMonth,
                best == null ? null : new Habit(best.title(), best.best()));
    }

    private Notes notes(Range range) {
        long created = queries.notesCreated(range);
        return created == 0 ? null : new Notes(created);
    }

    private Attendance attendance(Range range) {
        long[] marks = queries.attendance(range);
        if (marks[0] + marks[1] + marks[2] == 0) return null;
        long counted = marks[0] + marks[1];
        return new Attendance(marks[0], marks[1], marks[2], counted == 0 ? null : percent(marks[0], counted));
    }

    private School school(Range range) {
        return queries.school(range)
                .map(s -> new School(s.course(), s.courses(), s.passed(), s.hours(), s.average(), s.index()))
                .orElse(null);
    }

    private Contests contests(Range range) {
        long[] c = queries.contests(range);
        if (c[0] + c[2] + c[3] == 0) return null;
        return new Contests(c[0], c[1], c[0] == 0 ? null : percent(c[1], c[0]), c[2], c[3]);
    }

    private Vehicles vehicles(Range range) {
        long km = queries.vehicleKm(range);
        VehicleSpend spend = queries.vehicleExpenses(range);
        if (km == 0 && spend.fuelUps() == 0 && spend.spent().signum() == 0) return null;
        return new Vehicles(km, spend.fuelUps(), spend.liters(), spend.spent());
    }

    private Deliveries deliveries(Range range) {
        long[] d = queries.deliveries(range);
        return d[0] + d[1] == 0 ? null : new Deliveries(d[0], d[1]);
    }

    private Achievements achievements(Range range) {
        long unlocked = queries.achievementsUnlocked(range);
        return unlocked == 0 ? null : new Achievements(unlocked);
    }

    private Groups groups(Range range) {
        long[] g = queries.groups(range);
        return g[0] + g[2] == 0 ? null : new Groups(g[0], g[1], g[2]);
    }

    private User user(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));
    }

    private int firstYear(User user) {
        return user.getCreatedAt().atZoneSameInstant(clock.getZone()).getYear();
    }

    private static int percent(long part, long whole) {
        return percent(BigDecimal.valueOf(part), BigDecimal.valueOf(whole));
    }

    /** Arredonda para baixo e nunca mostra 0% ou 100% (nem -100%) quando a parte não é exatamente nula ou total. */
    private static int percent(BigDecimal part, BigDecimal whole) {
        int value = part.multiply(BigDecimal.valueOf(100)).divide(whole, 0, RoundingMode.DOWN).intValue();
        if (value == 0 && part.signum() != 0) return part.signum() * whole.signum();
        return value;
    }
}
