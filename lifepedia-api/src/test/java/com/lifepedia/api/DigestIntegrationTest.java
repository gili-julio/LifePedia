package com.lifepedia.api;

import com.jayway.jsonpath.JsonPath;
import com.lifepedia.api.notification.digest.DailyDigestService;
import com.lifepedia.api.notification.digest.WeeklyDigestService;
import com.lifepedia.api.notification.push.PushMessage;
import com.lifepedia.api.notification.push.PushService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class DigestIntegrationTest extends ApiTestSupport {

    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");
    private static final String SETTINGS = "/api/notifications/settings";

    @MockitoBean
    PushService push;

    @Autowired
    DailyDigestService daily;

    @Autowired
    WeeklyDigestService weekly;

    @Autowired
    JdbcClient jdbc;

    @Test
    void dayPartsRespectHiddenModulesTurnedOffPartsAndNeverCarryValues() {
        String alice = registerAndGetBearer("Alice", newUsername());
        String bob = registerAndGetBearer("Bob", newUsername());
        UUID bobId = UUID.fromString(userId(bob));
        LocalDate day = LocalDate.now(TOKYO).plusDays(5);
        assertThat(send("PUT", bob, SETTINGS, settings("08:00", "{}", "[\"HABITS\"]", false, 1, true))).hasStatusOk();
        assertThat(send("PUT", bob, "/api/users/me/preferences", """
                {"sidebarIcons":false,"hiddenModules":["DELIVERIES"]}""")).hasStatusOk();

        post(bob, "/api/tasks", """
                {"title":"Dentista","dueDate":"%s","dueTime":"09:30"}""".formatted(day));
        post(bob, "/api/tasks", """
                {"title":"Beber água","dueDate":"%s","habit":true,"repeat":{"unit":"DAY","interval":1}}""".formatted(day.minusDays(1)));
        post(bob, "/api/finance/recurring", """
                {"description":"Internet","type":"EXPENSE","categoryId":"%s","amount":129.90,"dayOfMonth":%d,"startMonth":"%s"}"""
                .formatted(categoryId(bob, "EXPENSE", "Contas da casa"), day.plusDays(2).getDayOfMonth(),
                        YearMonth.from(day).minusMonths(1)));
        post(bob, "/api/attendance", """
                {"name":"Inglês","color":"#3366ff","weekdays":[1,2,3,4,5,6,7],"time":"19:00","durationMinutes":60,
                 "startDate":"%s","endDate":null,"maxAbsences":2,"taskId":null}""".formatted(day.minusDays(1)));
        String vehicle = JsonPath.read(post(bob, "/api/vehicles", """
                {"type":"CAR","name":"Carro azul","odometer":1000}"""), "$.vehicle.id");
        assertThat(send("POST", bob, "/api/vehicles/" + vehicle + "/documents", """
                {"kind":"IPVA","name":"IPVA","dueOn":"%s","amount":900}""".formatted(day.plusDays(1)))).hasStatus2xxSuccessful();
        delivery(bobId, "Fone novo", day);
        post(alice, "/api/tasks", """
                {"title":"Consulta da Alice","dueDate":"%s","dueTime":"10:00"}""".formatted(day));

        daily.run(at(day, 7, 59));
        assertThat(digestIds(bobId, "DAILY_DIGEST")).isEmpty();
        daily.run(at(day, 8, 0));
        daily.run(at(day, 8, 1));
        List<UUID> ids = digestIds(bobId, "DAILY_DIGEST");
        assertThat(ids).hasSize(1);

        String data = jdbc.sql("select data::text from notifications where id = :id").param("id", ids.getFirst())
                .query(String.class).single();
        assertThat(JsonPath.<String>read(data, "$.day")).isEqualTo(day.toString());
        assertThat(JsonPath.<String>read(data, "$.parts").split(","))
                .containsExactlyInAnyOrder("TASKS:1", "EVENTS:1", "BILLS:1", "VEHICLES:1");
        assertThat(JsonPath.<String>read(data, "$.count")).isEqualTo("4");
        assertThat(data).doesNotContain("129").doesNotContain("900").doesNotContain("Dentista").doesNotContain("Internet");

        PushMessage message = pushFor(bobId);
        assertThat(message.body()).isEqualTo("Seu dia: 1 compromisso, 1 tarefa, 1 conta vencendo e mais 1 item");
        assertThat(message.body()).doesNotContain("R$").doesNotContain("129").doesNotContain("Dentista");
        assertThat(message.url()).isEqualTo("/notificacoes/resumo/" + ids.getFirst());

        String view = body(send("GET", bob, "/api/notifications/" + ids.getFirst() + "/digest", null));
        assertThat(JsonPath.<String>read(view, "$.kind")).isEqualTo("DAY");
        assertThat(JsonPath.<List<String>>read(view, "$.sections[*].section"))
                .containsExactly("TASKS", "EVENTS", "BILLS", "VEHICLES");
        assertThat(JsonPath.<List<String>>read(view, "$.sections[0].items[*].title")).containsExactly("Dentista");
        assertThat(JsonPath.<List<String>>read(view, "$.sections[0].items[*].time")).containsExactly("09:30");
        assertThat(JsonPath.<List<Double>>read(view, "$.sections[2].items[*].amount")).containsExactly(129.9);
        assertThat(JsonPath.<List<String>>read(view, "$.sections[2].items[*].date")).containsExactly(day.plusDays(2).toString());
        assertThat(JsonPath.<List<String>>read(view, "$.sections[3].items[*].detail")).containsExactly("Carro azul");

        // Sem nada escondido nem desligado, as outras partes aparecem (e a Alice nunca entra no resumo do Bob).
        assertThat(send("PUT", bob, "/api/users/me/preferences", """
                {"sidebarIcons":false,"hiddenModules":[]}""")).hasStatusOk();
        assertThat(send("PUT", bob, SETTINGS, settings("08:00", "{}", "[]", false, 1, true))).hasStatusOk();
        String full = body(send("GET", bob, "/api/notifications/" + ids.getFirst() + "/digest", null));
        assertThat(JsonPath.<List<String>>read(full, "$.sections[*].section"))
                .containsExactly("TASKS", "HABITS", "EVENTS", "BILLS", "DELIVERIES", "VEHICLES");
        assertThat(JsonPath.<List<String>>read(full, "$.sections[*].items[*].title"))
                .contains("Beber água", "Fone novo").doesNotContain("Consulta da Alice");

        assertThat(send("GET", alice, "/api/notifications/" + ids.getFirst() + "/digest", null)).hasStatus(404);
    }

    @Test
    void todayAndWeekNeedLoginAndCreateNothing() {
        String bob = registerAndGetBearer();
        UUID bobId = UUID.fromString(userId(bob));
        assertThat(send("PUT", bob, SETTINGS, settings("08:00", "{}", "[]", false, 1, false))).hasStatusOk();
        LocalDate today = LocalDate.now(TOKYO);
        post(bob, "/api/tasks", """
                {"title":"Mercado","dueDate":"%s","dueTime":"18:00"}""".formatted(today));

        assertThat(send("GET", bob, "/api/digest/today", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.kind").isEqualTo("DAY");
            assertThat(json).extractingPath("$.from").isEqualTo(today.toString());
            assertThat(json).extractingPath("$.homeCard").isEqualTo(false);
            assertThat(json).extractingPath("$.sections[0].items[0].title").isEqualTo("Mercado");
        });
        assertThat(send("GET", bob, "/api/digest/week", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.kind").isEqualTo("WEEK");
            assertThat(json).extractingPath("$.to").isEqualTo(today.plusDays(6).toString());
            assertThat(json).extractingPath("$.recap.from").isEqualTo(today.minusDays(7).toString());
        });
        assertThat(digestIds(bobId, "DAILY_DIGEST")).isEmpty();
        assertThat(mvc.get().uri("/api/digest/today").exchange()).hasStatus(401);
        assertThat(mvc.get().uri("/api/digest/week").exchange()).hasStatus(401);
    }

    @Test
    void wrongIdTypeIsAGenericBadRequestWithoutEchoingTheValue() {
        String bob = registerAndGetBearer();
        assertThat(send("GET", bob, "/api/notifications/zzsegredo/digest", null)).satisfies(res -> {
            assertThat(res).hasStatus(400);
            assertThat(res).bodyJson().extractingPath("$.detail").isEqualTo("Parâmetro inválido na requisição.");
            assertThat(res).bodyText().doesNotContain("zzsegredo").doesNotContain("instance");
        });
        assertThat(send("GET", bob, "/api/notifications/" + UUID.randomUUID() + "/digest", null)).hasStatus(404);
    }

    @Test
    void weeklyDigestGoesOutOnceOnTheChosenDayInThePersonsZone() {
        String alice = registerAndGetBearer();
        String bob = registerAndGetBearer();
        UUID bobId = UUID.fromString(userId(bob));
        LocalDate day = LocalDate.now(TOKYO).plusDays(3);
        assertThat(send("PUT", bob, SETTINGS, settings("08:00", "{}", "[]", true, day.getDayOfWeek().getValue(), true)))
                .bodyJson().satisfies(json -> {
                    assertThat(json).extractingPath("$.weeklyEnabled").isEqualTo(true);
                    assertThat(json).extractingPath("$.weeklyDay").isEqualTo(day.getDayOfWeek().getValue());
                });
        post(bob, "/api/tasks", """
                {"title":"Reunião de pais","dueDate":"%s","dueTime":"10:00"}""".formatted(day.plusDays(2)));
        post(bob, "/api/tasks", """
                {"title":"Vacina do gato","dueDate":"%s","dueTime":"15:00"}""".formatted(day.plusDays(9)));
        String done = JsonPath.read(post(bob, "/api/tasks", """
                {"title":"Arrumar a garagem"}"""), "$.id");
        assertThat(send("PUT", bob, "/api/tasks/" + done + "/status", """
                {"date":null,"status":"DONE"}""")).hasStatus(204);

        weekly.run(at(day.minusDays(1), 8, 0));
        weekly.run(at(day, 7, 59));
        assertThat(digestIds(bobId, "WEEKLY_DIGEST")).isEmpty();
        weekly.run(at(day, 8, 0));
        weekly.run(at(day, 8, 5));
        weekly.run(at(day, 10, 0));
        List<UUID> ids = digestIds(bobId, "WEEKLY_DIGEST");
        assertThat(ids).hasSize(1);
        assertThat(jdbc.sql("select last_weekly_date from notification_settings where user_id = :id").param("id", bobId)
                .query(LocalDate.class).single()).isEqualTo(day);
        String data = jdbc.sql("select data::text from notifications where id = :id").param("id", ids.getFirst())
                .query(String.class).single();
        assertThat(JsonPath.<String>read(data, "$.done")).isEqualTo("1");
        assertThat(JsonPath.<String>read(data, "$.parts")).isEqualTo("TASKS:1");
        assertThat(pushFor(bobId).body()).isEqualTo("Sua semana: 1 tarefa concluída. Vem aí 1 tarefa");

        assertThat(send("GET", bob, "/api/notifications/" + ids.getFirst() + "/digest", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.kind").isEqualTo("WEEK");
            assertThat(json).extractingPath("$.from").isEqualTo(day.toString());
            assertThat(json).extractingPath("$.to").isEqualTo(day.plusDays(6).toString());
            assertThat(json).extractingPath("$.recap.tasksDone").asNumber().isEqualTo(1);
            assertThat(json).extractingPath("$.sections[0].items[0].title").isEqualTo("Reunião de pais");
        });
        assertThat(send("GET", alice, "/api/notifications/" + ids.getFirst() + "/digest", null)).hasStatus(404);

        // Uma semana depois sai de novo; desligado, não sai mais.
        weekly.run(at(day.plusDays(7), 8, 0));
        assertThat(digestIds(bobId, "WEEKLY_DIGEST")).hasSize(2);
        assertThat(send("PUT", bob, SETTINGS, settings("08:00", "{}", "[]", false, day.getDayOfWeek().getValue(), true)))
                .hasStatusOk();
        weekly.run(at(day.plusDays(14), 8, 0));
        assertThat(digestIds(bobId, "WEEKLY_DIGEST")).hasSize(2);
    }

    @Test
    void noDigestOnTheSignUpDayInThePersonsZone() {
        String bob = registerAndGetBearer();
        UUID bobId = UUID.fromString(userId(bob));
        LocalDate today = LocalDate.now(TOKYO);
        assertThat(send("PUT", bob, SETTINGS, settings("08:00", "{}", "[]", true, today.getDayOfWeek().getValue(), true)))
                .hasStatusOk();
        post(bob, "/api/tasks", """
                {"title":"Feira","dueDate":"%s","dueTime":"18:00"}""".formatted(today));

        daily.run(at(today, 8, 0));
        weekly.run(at(today, 8, 0));
        assertThat(digestIds(bobId, "DAILY_DIGEST")).isEmpty();
        assertThat(digestIds(bobId, "WEEKLY_DIGEST")).isEmpty();

        jdbc.sql("update users set created_at = created_at - interval '1 day' where id = :id").param("id", bobId).update();
        daily.run(at(today, 8, 1));
        weekly.run(at(today, 8, 1));
        assertThat(digestIds(bobId, "DAILY_DIGEST")).hasSize(1);
        assertThat(digestIds(bobId, "WEEKLY_DIGEST")).hasSize(1);
    }

    @Test
    void newSettingsAreValidatedKeptWhenMissingAndExported() {
        String bob = registerAndGetBearer();
        assertThat(send("GET", bob, SETTINGS, null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.weeklyEnabled").isEqualTo(false);
            assertThat(json).extractingPath("$.weeklyDay").isEqualTo(1);
            assertThat(json).extractingPath("$.homeCard").isEqualTo(true);
            assertThat(json).extractingPath("$.digestOff").asArray().isEmpty();
            assertThat(json).extractingPath("$.nextWeekly").isNull();
        });
        assertThat(send("PUT", bob, SETTINGS, settings("08:00", "{}", "[]", true, 0, true))).hasStatus(400);
        assertThat(send("PUT", bob, SETTINGS, settings("08:00", "{}", "[]", true, 8, true))).hasStatus(400);
        assertThat(send("PUT", bob, SETTINGS, settings("08:00", "{}", "[\"QUALQUER\"]", true, 1, true))).hasStatus(400)
                .bodyJson().extractingPath("$.detail").isEqualTo("Opção desconhecida na requisição.");

        String body = body(send("PUT", bob, SETTINGS, settings("09:15", "{}", "[\"BILLS\",\"TASKS\"]", true, 7, false)));
        assertThat(JsonPath.<List<String>>read(body, "$.digestOff")).containsExactly("TASKS", "BILLS");
        assertThat(JsonPath.<Integer>read(body, "$.weeklyDay")).isEqualTo(7);
        assertThat(JsonPath.<Boolean>read(body, "$.homeCard")).isFalse();
        OffsetDateTime next = OffsetDateTime.parse(JsonPath.read(body, "$.nextWeekly.at"));
        ZoneId zone = ZoneId.of(JsonPath.read(body, "$.timeZone"));
        assertThat(next.atZoneSameInstant(zone).getDayOfWeek().getValue()).isEqualTo(7);
        assertThat(next.atZoneSameInstant(zone).toLocalTime().toString()).isEqualTo("09:15");

        // Pedido no formato antigo (sem os campos novos) mantém o que estava gravado.
        assertThat(send("PUT", bob, SETTINGS, """
                {"quietEnabled":false,"quietStart":"22:00","quietEnd":"07:00","digestTime":"09:15","timeZone":"%s","modes":{}}"""
                .formatted(zone.getId()))).bodyJson().satisfies(json -> {
                    assertThat(json).extractingPath("$.weeklyEnabled").isEqualTo(true);
                    assertThat(json).extractingPath("$.digestOff").asArray().containsExactly("TASKS", "BILLS");
                });
        assertThat(send("GET", bob, "/api/account/export", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.notifications.weeklyEnabled").isEqualTo(true);
            assertThat(json).extractingPath("$.notifications.weeklyDay").isEqualTo(7);
            assertThat(json).extractingPath("$.notifications.homeCard").isEqualTo(false);
            assertThat(json).extractingPath("$.notifications.digestOff").asArray().containsExactly("TASKS", "BILLS");
        });
    }

    private void delivery(UUID userId, String name, LocalDate estimated) {
        OffsetDateTime at = OffsetDateTime.now().minusDays(10);
        jdbc.sql("""
                        insert into deliveries (id, user_id, name, tracking_code, status, tracked_status, estimated_from,
                                                estimated_to, latest_at, created_at, updated_at)
                        values (:id, :u, :name, :code, 'IN_TRANSIT', 'IN_TRANSIT', :d, :d, :at, :at, :at)""")
                .param("id", UUID.randomUUID()).param("u", userId).param("name", name)
                .param("code", "BR" + UUID.randomUUID().toString().substring(0, 8)).param("d", estimated).param("at", at)
                .update();
    }

    private List<UUID> digestIds(UUID userId, String type) {
        return jdbc.sql("select id from notifications where user_id = :id and type = :type order by created_at")
                .param("id", userId).param("type", type).query(UUID.class).list();
    }

    @SuppressWarnings("unchecked")
    private PushMessage pushFor(UUID userId) {
        ArgumentCaptor<Map<UUID, PushMessage>> captor = ArgumentCaptor.forClass(Map.class);
        verify(push, atLeastOnce()).sendEach(captor.capture());
        return captor.getAllValues().stream().filter(m -> m.containsKey(userId)).map(m -> m.get(userId))
                .reduce((first, second) -> second).orElseThrow();
    }

    private static Instant at(LocalDate day, int hour, int minute) {
        return day.atTime(hour, minute).atZone(TOKYO).toInstant();
    }

    private static String settings(String digest, String modes, String off, boolean weekly, int weeklyDay, boolean homeCard) {
        return """
                {"quietEnabled":false,"quietStart":"22:00","quietEnd":"07:00","digestTime":"%s","timeZone":"Asia/Tokyo",
                 "modes":%s,"digestOff":%s,"weeklyEnabled":%s,"weeklyDay":%d,"homeCard":%s}"""
                .formatted(digest, modes, off, weekly, weeklyDay, homeCard);
    }
}
