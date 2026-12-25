package com.lifepedia.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class RetrospectiveIntegrationTest extends ApiTestSupport {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final LocalDate today = LocalDate.now(ZONE);
    private final int year = today.getYear();
    private final LocalDate jan1 = LocalDate.of(year, 1, 1);
    private final LocalDate lastYearEnd = jan1.minusDays(1);

    @Autowired
    JdbcClient jdbc;

    @Test
    void yearNumbersOnlyFromTheOwnerAndInsideTheYear() {
        String alice = registerAndGetBearer();
        UUID aliceId = UUID.fromString(userId(alice));
        String bob = registerAndGetBearer();
        UUID bobId = UUID.fromString(userId(bob));
        jdbc.sql("update users set created_at = :at where id = :id")
                .param("at", at(LocalDate.of(year - 1, 1, 15), 12, 0)).param("id", aliceId).update();

        int months = YearMonth.from(today).getMonthValue();
        String salaryCat = categoryId(alice, "INCOME", "Salário");
        String salary = JsonPath.read(post(alice, "/api/finance/recurring", """
                {"description":"Salário","type":"INCOME","categoryId":"%s","amount":5000,"startMonth":"%s"}"""
                .formatted(salaryCat, YearMonth.of(year - 1, 6))), "$.id");
        assertThat(send("PUT", alice, "/api/finance/recurring/" + salary + "/adjustments/" + YearMonth.of(year, 1), """
                {"amount":6000}""")).hasStatusOk();
        post(alice, "/api/finance/recurring", """
                {"description":"Aluguel","type":"EXPENSE","categoryId":"%s","amount":1500,"startMonth":"%s","endMonth":"%s"}"""
                .formatted(categoryId(alice, "EXPENSE", "Moradia"), YearMonth.of(year - 1, 3), YearMonth.of(year, 1)));
        String food = categoryId(alice, "EXPENSE", "Alimentação");
        transaction(alice, food, "300", jan1);
        transaction(alice, food, "200", today);
        transaction(alice, categoryId(alice, "EXPENSE", "Lazer"), "100", lastYearEnd);
        String invest = JsonPath.read(post(alice, "/api/finance/categories", """
                {"name":"Investir","type":"EXPENSE","color":"#0d9488"}"""), "$.id");
        transaction(alice, invest, "400", jan1);

        String taskA = JsonPath.read(post(alice, "/api/tasks", """
                {"title":"Ler"}"""), "$.id");
        String taskB = JsonPath.read(post(alice, "/api/tasks", """
                {"title":"Arrumar"}"""), "$.id");
        done(alice, "/api/tasks/" + taskA);
        done(alice, "/api/tasks/" + taskB);
        jdbc.sql("update task_occurrences set completed_at = :at where task_id = :id")
                .param("at", at(lastYearEnd, 23, 30)).param("id", UUID.fromString(taskB)).update();
        String groupId = JsonPath.read(post(alice, "/api/groups", """
                {"name":"Casa"}"""), "$.id");
        String groupTask = JsonPath.read(post(alice, "/api/groups/" + groupId + "/tasks", """
                {"title":"Lixo"}"""), "$.id");
        done(alice, "/api/groups/" + groupId + "/tasks/" + groupTask);
        LocalDate habitStart = today.minusDays(2);
        String habit = JsonPath.read(post(alice, "/api/tasks", """
                {"title":"Correr","dueDate":"%s","habit":true,"repeat":{"unit":"DAY","interval":1}}""".formatted(habitStart)), "$.id");
        int habitDays = 0;
        int habitChecks = 0;
        for (LocalDate d = habitStart; !d.isAfter(today); d = d.plusDays(1)) {
            assertThat(send("PUT", alice, "/api/tasks/" + habit + "/status", """
                    {"date":"%s","status":"DONE"}""".formatted(d))).hasStatus(204);
            habitChecks++;
            if (d.getYear() == year) habitDays++;
        }

        note(aliceId, at(jan1, 0, 30), false);
        note(aliceId, at(today, 0, 1), false);
        note(aliceId, at(lastYearEnd, 23, 30), false);
        note(aliceId, at(jan1, 9, 0), true);

        for (String mark : List.of("PRESENT", "PRESENT", "PRESENT", "ABSENT", "CANCELED")) {
            UUID commitment = UUID.randomUUID();
            jdbc.sql("""
                            insert into commitments (id, user_id, name, color, weekdays, start_time, duration_minutes, start_date,
                                                     max_absences, created_at, updated_at)
                            values (:id, :u, 'Aula', '#1d4ed8', array[1, 3], '19:00', 60, :start, 5, now(), now())""")
                    .param("id", commitment).param("u", aliceId).param("start", lastYearEnd.minusDays(30)).update();
            insertMark(commitment, jan1, mark);
            insertMark(commitment, lastYearEnd, "PRESENT");
        }

        UUID vehicle = UUID.randomUUID();
        jdbc.sql("insert into vehicles (id, user_id, type, name, created_at, updated_at) values (:id, :u, 'CAR', 'Carro', now(), now())")
                .param("id", vehicle).param("u", aliceId).update();
        reading(vehicle, aliceId, 10000, lastYearEnd);
        reading(vehicle, aliceId, 10500, jan1);
        reading(vehicle, aliceId, 12000, jan1);
        expense(vehicle, aliceId, "FUEL", "250", "40", jan1);
        expense(vehicle, aliceId, "FUEL", "200", "30", jan1);
        expense(vehicle, aliceId, "SERVICE", "500", null, jan1);
        expense(vehicle, aliceId, "FUEL", "100", "20", lastYearEnd);

        delivery(aliceId, "DELIVERED", at(jan1, 10, 0), at(jan1, 15, 0));
        delivery(aliceId, "DELIVERED", at(jan1, 10, 0), at(today, 0, 5));
        delivery(aliceId, "IN_TRANSIT", at(jan1, 10, 0), null);
        delivery(aliceId, "DELIVERED", at(lastYearEnd, 10, 0), at(lastYearEnd, 23, 0));

        UUID question = UUID.randomUUID();
        jdbc.sql("""
                        insert into contest_questions (id, kind, status, origin, discipline, statement, base_difficulty, difficulty,
                                                       fingerprint, created_at, updated_at)
                        values (:id, 'MULTIPLE_CHOICE', 'DRAFT', 'MANUAL', 'Português', 'Questão inventada', 'MEDIUM', 'MEDIUM',
                                :fp, now(), now())""")
                .param("id", question).param("fp", UUID.randomUUID().toString().replace("-", "")).update();
        for (boolean correct : List.of(true, true, true, false)) answer(aliceId, question, correct, at(jan1, 8, 0));
        answer(aliceId, question, true, at(lastYearEnd, 8, 0));
        jdbc.sql("""
                        insert into contest_essays (id, user_id, question_id, text, score, max_points, feedback, created_at, updated_at)
                        values (:id, :u, :q, 'Texto inventado', 7, 10, 'Bom', :at, :at)""")
                .param("id", UUID.randomUUID()).param("u", aliceId).param("q", question).param("at", at(jan1, 9, 0)).update();
        jdbc.sql("""
                        insert into contest_attempts (id, user_id, name, duration_minutes, started_at, finished_at, created_at, updated_at)
                        values (:id, :u, 'Simulado', 60, :start, :end, :start, :start)""")
                .param("id", UUID.randomUUID()).param("u", aliceId).param("start", at(jan1, 9, 0))
                .param("end", at(jan1, 10, 0)).update();

        UUID enrollment = UUID.randomUUID();
        jdbc.sql("""
                        insert into school_enrollments (id, user_id, kind, course, active, color, scale, pass_average, low_average,
                                                        min_unit, min_attendance, position, created_at, updated_at)
                        values (:id, :u, 'UNDERGRADUATE', 'Engenharia Inventada', true, '#c2410c', 'NUMERIC', 7, 5, 3, 75, 0,
                                now(), now())""")
                .param("id", enrollment).param("u", aliceId).update();
        course(enrollment, aliceId, (year - 1) + ".2", "APR", 60, "9");
        course(enrollment, aliceId, year + ".1", "APR", 60, "8");
        course(enrollment, aliceId, year + ".1", "REP", 30, "5");
        course(enrollment, aliceId, year + ".2", "MATR", 60, null);

        jdbc.sql("insert into user_achievements (id, user_id, code, level, unlocked_at) values (:id, :u, 'FRIENDS', 1, :at)")
                .param("id", UUID.randomUUID()).param("u", aliceId).param("at", at(lastYearEnd, 12, 0)).update();
        message(UUID.fromString(groupId), aliceId, "Oi", at(jan1, 12, 0));
        message(UUID.fromString(groupId), aliceId, "Tudo bem?", at(today, 0, 2));
        jdbc.sql("""
                        insert into group_messages (id, group_id, user_id, body, deleted_at, created_at, updated_at)
                        values (:id, :g, :u, null, now(), :at, :at)""")
                .param("id", UUID.randomUUID()).param("g", UUID.fromString(groupId)).param("u", aliceId)
                .param("at", at(jan1, 12, 0)).update();

        transaction(bob, categoryId(bob, "EXPENSE", "Alimentação"), "999", today);
        String bobTask = JsonPath.read(post(bob, "/api/tasks", """
                {"title":"Bob"}"""), "$.id");
        done(bob, "/api/tasks/" + bobTask);
        note(bobId, at(today, 0, 1), false);

        long achievements = jdbc.sql("select count(*) from user_achievements where user_id = :u and unlocked_at >= :start")
                .param("u", aliceId).param("start", at(jan1, 0, 0)).query(Long.class).single();
        int income = 5000 * months + 1000;
        MvcTestResult result = send("GET", alice, "/api/retrospective/" + year, null);
        assertThat(result).hasStatusOk();
        String json = body(result);
        assertThat(JsonPath.<Integer>read(json, "$.year")).isEqualTo(year);
        assertThat(JsonPath.<List<Integer>>read(json, "$.years")).containsExactly(year, year - 1);
        assertThat(JsonPath.<String>read(json, "$.to")).isEqualTo(today.toString());
        assertThat(JsonPath.<Boolean>read(json, "$.complete")).isFalse();

        assertThat(number(json, "$.finance.income")).isEqualTo(income);
        assertThat(number(json, "$.finance.expense")).isEqualTo(2000);
        assertThat(number(json, "$.finance.invested")).isEqualTo(400);
        assertThat(number(json, "$.finance.balance")).isEqualTo(income - 2400);
        assertThat(JsonPath.<Integer>read(json, "$.finance.entries")).isEqualTo(3);
        assertThat(JsonPath.<List<String>>read(json, "$.finance.categories[*].name")).containsExactly("Moradia", "Alimentação");
        assertThat(JsonPath.<List<Integer>>read(json, "$.finance.categories[*].percent")).containsExactly(75, 25);
        assertThat(JsonPath.<Integer>read(json, "$.finance.savedPercent"))
                .isEqualTo((int) ((income - 2400) * 100L / income));

        long tasksDone = 2L;
        assertThat(number(json, "$.tasks.done")).isEqualTo(tasksDone);
        assertThat(number(json, "$.tasks.groupDone")).isEqualTo(1);
        assertThat(number(json, "$.tasks.habitDays")).isEqualTo(habitChecks);
        assertThat(JsonPath.<List<Number>>read(json, "$.tasks.byMonth")).hasSize(12);
        assertThat(JsonPath.<Number>read(json, "$.tasks.byMonth[" + (months - 1) + "]").longValue()).isEqualTo(tasksDone);
        assertThat(JsonPath.<String>read(json, "$.tasks.bestMonth")).isEqualTo(YearMonth.from(today).toString());
        assertThat(JsonPath.<String>read(json, "$.tasks.habit.title")).isEqualTo("Correr");
        assertThat(JsonPath.<Integer>read(json, "$.tasks.habit.best")).isEqualTo(habitDays);

        assertThat(number(json, "$.notes.created")).isEqualTo(2);
        assertThat(number(json, "$.attendance.present")).isEqualTo(3);
        assertThat(number(json, "$.attendance.absent")).isEqualTo(1);
        assertThat(number(json, "$.attendance.canceled")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(json, "$.attendance.rate")).isEqualTo(75);

        assertThat(JsonPath.<String>read(json, "$.school.course")).isEqualTo("Engenharia Inventada");
        assertThat(number(json, "$.school.courses")).isEqualTo(3);
        assertThat(number(json, "$.school.passed")).isEqualTo(1);
        assertThat(number(json, "$.school.hours")).isEqualTo(60);
        assertThat(JsonPath.<Number>read(json, "$.school.average").doubleValue()).isEqualTo(7.0);
        assertThat(JsonPath.<Number>read(json, "$.school.index").doubleValue()).isEqualTo(7.8);

        assertThat(number(json, "$.contests.answered")).isEqualTo(4);
        assertThat(number(json, "$.contests.correct")).isEqualTo(3);
        assertThat(JsonPath.<Integer>read(json, "$.contests.rate")).isEqualTo(75);
        assertThat(number(json, "$.contests.essays")).isEqualTo(1);
        assertThat(number(json, "$.contests.attempts")).isEqualTo(1);

        assertThat(number(json, "$.vehicles.km")).isEqualTo(2000);
        assertThat(number(json, "$.vehicles.fuelUps")).isEqualTo(2);
        assertThat(JsonPath.<Number>read(json, "$.vehicles.liters").doubleValue()).isEqualTo(70.0);
        assertThat(JsonPath.<Number>read(json, "$.vehicles.spent").doubleValue()).isEqualTo(950.0);

        assertThat(number(json, "$.deliveries.delivered")).isEqualTo(2);
        assertThat(number(json, "$.deliveries.tracked")).isEqualTo(3);
        assertThat(achievements).isPositive();
        assertThat(number(json, "$.achievements.unlocked")).isEqualTo(achievements);
        assertThat(number(json, "$.groups.joined")).isEqualTo(1);
        assertThat(number(json, "$.groups.total")).isEqualTo(1);
        assertThat(number(json, "$.groups.messages")).isEqualTo(2);

        String previous = body(send("GET", alice, "/api/retrospective/" + (year - 1), null));
        assertThat(JsonPath.<Boolean>read(previous, "$.complete")).isTrue();
        assertThat(number(previous, "$.finance.expense")).isEqualTo(1500L * 10 + 100);
        assertThat(number(previous, "$.notes.created")).isEqualTo(1);
        assertThat(number(previous, "$.contests.answered")).isEqualTo(1);
        assertThat(number(previous, "$.deliveries.delivered")).isEqualTo(1);
        assertThat(JsonPath.<Object>read(previous, "$.groups")).isNull();

        String bobs = body(send("GET", bob, "/api/retrospective/" + year, null));
        assertThat(number(bobs, "$.finance.expense")).isEqualTo(999);
        assertThat(number(bobs, "$.finance.income")).isZero();
        assertThat(number(bobs, "$.tasks.done")).isEqualTo(1);
        assertThat(number(bobs, "$.notes.created")).isEqualTo(1);
        for (String block : List.of("attendance", "school", "contests", "vehicles", "deliveries", "groups")) {
            assertThat(JsonPath.<Object>read(bobs, "$." + block)).as(block).isNull();
        }
        assertThat(JsonPath.<List<Integer>>read(bobs, "$.years")).containsExactly(year);

        assertThat(send("PUT", alice, "/api/users/me/preferences", """
                {"sidebarIcons":false,"hiddenModules":["VEHICLES","FINANCE"]}""")).hasStatusOk();
        String hidden = body(send("GET", alice, "/api/retrospective/" + year, null));
        assertThat(JsonPath.<Object>read(hidden, "$.vehicles")).isNull();
        assertThat(JsonPath.<Object>read(hidden, "$.finance")).isNull();
        assertThat(number(hidden, "$.tasks.done")).isEqualTo(tasksDone);

        int expectedDefault = today.getMonthValue() == 1 ? year - 1 : year;
        assertThat(JsonPath.<Integer>read(body(send("GET", alice, "/api/retrospective", null)), "$.year")).isEqualTo(expectedDefault);
        assertThat(JsonPath.<Integer>read(body(send("GET", bob, "/api/retrospective", null)), "$.year")).isEqualTo(year);
    }

    @Test
    void invalidYearAndNoToken() {
        String bearer = registerAndGetBearer();
        assertThat(send("GET", bearer, "/api/retrospective/" + (year - 1), null)).hasStatus(400);
        assertThat(send("GET", bearer, "/api/retrospective/" + (year + 1), null)).hasStatus(400);
        assertThat(send("GET", bearer, "/api/retrospective/abc", null)).hasStatus(400);
        String empty = body(send("GET", bearer, "/api/retrospective/" + year, null));
        assertThat(JsonPath.<Object>read(empty, "$.finance")).isNull();
        assertThat(JsonPath.<Object>read(empty, "$.tasks")).isNull();
        assertThat(mvc.get().uri("/api/retrospective/" + year).exchange()).hasStatus(401);
        assertThat(mvc.get().uri("/api/retrospective").exchange()).hasStatus(401);
    }

    @Test
    void percentsRoundDownWithoutReachingTheEdgesByRounding() {
        String bearer = registerAndGetBearer();
        transaction(bearer, "INCOME", categoryId(bearer, "INCOME", "Salário"), "1000", today);
        transaction(bearer, categoryId(bearer, "EXPENSE", "Moradia"), "2.99", today);
        transaction(bearer, categoryId(bearer, "EXPENSE", "Alimentação"), "0.01", today);
        String json = body(send("GET", bearer, "/api/retrospective/" + year, null));
        assertThat(JsonPath.<Integer>read(json, "$.finance.savedPercent")).isEqualTo(99);
        assertThat(JsonPath.<List<String>>read(json, "$.finance.categories[*].name")).containsExactly("Moradia", "Alimentação");
        assertThat(JsonPath.<List<Integer>>read(json, "$.finance.categories[*].percent")).containsExactly(99, 1);
    }

    private void transaction(String bearer, String category, String amount, LocalDate date) {
        transaction(bearer, "EXPENSE", category, amount, date);
    }

    private void transaction(String bearer, String type, String category, String amount, LocalDate date) {
        post(bearer, "/api/finance/transactions", """
                {"description":"Item","type":"%s","categoryId":"%s","amount":%s,"date":"%s"}"""
                .formatted(type, category, amount, date));
    }

    private void done(String bearer, String taskUri) {
        assertThat(send("PUT", bearer, taskUri + "/status", """
                {"date":null,"status":"DONE"}""")).hasStatus(204);
    }

    private void note(UUID userId, OffsetDateTime createdAt, boolean deleted) {
        jdbc.sql("""
                        insert into notes (id, user_id, created_by, title, content, deleted_at, created_at, updated_at)
                        values (:id, :u, :u, 'Nota', 'Texto', :deleted, :at, :at)""")
                .param("id", UUID.randomUUID()).param("u", userId).param("deleted", deleted ? createdAt : null)
                .param("at", createdAt).update();
    }

    private void insertMark(UUID commitment, LocalDate date, String status) {
        jdbc.sql("""
                        insert into commitment_marks (id, commitment_id, mark_date, status, created_at, updated_at)
                        values (:id, :c, :d, :s, now(), now())""")
                .param("id", UUID.randomUUID()).param("c", commitment).param("d", date).param("s", status).update();
    }

    private void reading(UUID vehicle, UUID userId, int km, LocalDate date) {
        jdbc.sql("""
                        insert into vehicle_readings (id, vehicle_id, user_id, km, read_on, created_at, updated_at)
                        values (:id, :v, :u, :km, :d, now(), now())""")
                .param("id", UUID.randomUUID()).param("v", vehicle).param("u", userId).param("km", km).param("d", date).update();
    }

    private void expense(UUID vehicle, UUID userId, String kind, String amount, String liters, LocalDate date) {
        jdbc.sql("""
                        insert into vehicle_expenses (id, vehicle_id, user_id, kind, spent_on, amount, liters, created_at, updated_at)
                        values (:id, :v, :u, :k, :d, cast(:amount as numeric), cast(:liters as numeric), now(), now())""")
                .param("id", UUID.randomUUID()).param("v", vehicle).param("u", userId).param("k", kind).param("d", date)
                .param("amount", amount).param("liters", liters).update();
    }

    private void delivery(UUID userId, String status, OffsetDateTime createdAt, OffsetDateTime deliveredAt) {
        jdbc.sql("""
                        insert into deliveries (id, user_id, name, tracking_code, status, tracked_status, delivered_at,
                                                created_at, updated_at)
                        values (:id, :u, 'Pacote', :code, :s, :s, :delivered, :at, :at)""")
                .param("id", UUID.randomUUID()).param("u", userId).param("code", "BR" + UUID.randomUUID().toString().substring(0, 8))
                .param("s", status).param("delivered", deliveredAt).param("at", createdAt).update();
    }

    private void answer(UUID userId, UUID question, boolean correct, OffsetDateTime at) {
        jdbc.sql("""
                        insert into contest_answers (id, user_id, question_id, answer, correct, created_at, updated_at)
                        values (:id, :u, :q, 'A', :c, :at, :at)""")
                .param("id", UUID.randomUUID()).param("u", userId).param("q", question).param("c", correct).param("at", at).update();
    }

    private void course(UUID enrollment, UUID userId, String period, String status, int hours, String average) {
        jdbc.sql("""
                        insert into school_courses (id, user_id, enrollment_id, period, name, hours, category, status, average,
                                                    units, links, created_at, updated_at)
                        values (:id, :u, :e, :p, 'Matéria', :h, 'MANDATORY', :s, cast(:avg as numeric), '[]', '[]', now(), now())""")
                .param("id", UUID.randomUUID()).param("u", userId).param("e", enrollment).param("p", period).param("h", hours)
                .param("s", status).param("avg", average).update();
    }

    private void message(UUID group, UUID userId, String text, OffsetDateTime at) {
        jdbc.sql("""
                        insert into group_messages (id, group_id, user_id, body, created_at, updated_at)
                        values (:id, :g, :u, :b, :at, :at)""")
                .param("id", UUID.randomUUID()).param("g", group).param("u", userId).param("b", text).param("at", at).update();
    }

    private static OffsetDateTime at(LocalDate date, int hour, int minute) {
        return date.atTime(LocalTime.of(hour, minute)).atZone(ZONE).toOffsetDateTime();
    }

    private static long number(String json, String path) {
        return JsonPath.<Number>read(json, path).longValue();
    }
}
