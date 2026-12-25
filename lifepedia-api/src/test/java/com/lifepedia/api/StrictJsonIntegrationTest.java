package com.lifepedia.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

/** Corpo JSON estrito: sem coerção de tipos nem chave repetida, campo desconhecido ignorado e 415 em pt-BR. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class StrictJsonIntegrationTest extends ApiTestSupport {

    private static final String SETTINGS = "/api/notifications/settings";
    private static final String CATEGORIES = "/api/finance/categories";
    private static final String INVALID = "Dados inválidos na requisição.";
    private static final String UNKNOWN_OPTION = "Opção desconhecida na requisição.";

    private final String month = YearMonth.now().toString();
    private final String day = YearMonth.now().atDay(1).toString();

    @Test
    void scalarsAreNotCoerced() {
        String me = registerAndGetBearer();
        assertThat(send("PUT", me, SETTINGS, settings("\"weeklyEnabled\":true,\"weeklyDay\":3,\"homeCard\":true"))).hasStatusOk();

        rejected(me, "PUT", SETTINGS, settings("\"homeCard\":5"), INVALID, "5");
        rejected(me, "PUT", SETTINGS, settings("\"homeCard\":1"), INVALID, null);
        rejected(me, "PUT", SETTINGS, settings("\"homeCard\":\"true\""), INVALID, null);
        rejected(me, "PUT", SETTINGS, settings("\"homeCard\":\"\""), INVALID, null);
        rejected(me, "PUT", SETTINGS, settings("\"weeklyDay\":3.5"), INVALID, "3.5");
        rejected(me, "PUT", SETTINGS, settings("\"weeklyDay\":3.0"), INVALID, null);
        rejected(me, "PUT", SETTINGS, settings("\"weeklyDay\":\"3\""), INVALID, null);
        rejected(me, "PUT", SETTINGS, settings("\"weeklyDay\":\"\""), INVALID, null);
        rejected(me, "PUT", SETTINGS, settings("\"weeklyDay\":true"), INVALID, null);
        rejected(me, "PUT", SETTINGS, settings("0", "{}", ""), INVALID, null);

        rejected(me, "POST", CATEGORIES, "{\"name\":5,\"type\":\"EXPENSE\",\"color\":\"#112233\"}", INVALID, null);
        rejected(me, "POST", CATEGORIES, "{\"name\":true,\"type\":\"EXPENSE\",\"color\":\"#112233\"}", INVALID, null);
        String food = categoryId(me, "EXPENSE", "Alimentação");
        for (String amount : new String[] {"\"120.50\"", "\"\"", "true"}) {
            rejected(me, "POST", "/api/finance/transactions", """
                    {"description":"Feira","type":"EXPENSE","categoryId":"%s","amount":%s,"date":"%s"}"""
                    .formatted(food, amount, day), INVALID, null);
        }
        assertThat(send("POST", me, "/api/finance/transactions", """
                {"description":"Feira","type":"EXPENSE","categoryId":"%s","amount":50,"date":"%s"}""".formatted(food, day)))
                .hasStatus(201);
        assertThat(send("GET", me, SETTINGS, null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.weeklyDay").isEqualTo(3);
            assertThat(json).extractingPath("$.homeCard").isEqualTo(true);
        });
    }

    @Test
    void enumsOnlyByName() {
        String me = registerAndGetBearer();
        rejected(me, "POST", CATEGORIES, "{\"name\":\"Pets\",\"type\":0,\"color\":\"#112233\"}", UNKNOWN_OPTION, null);
        rejected(me, "POST", CATEGORIES, "{\"name\":\"Pets\",\"type\":\"1\",\"color\":\"#112233\"}", UNKNOWN_OPTION, null);
        rejected(me, "POST", CATEGORIES, "{\"name\":\"Pets\",\"type\":\"\",\"color\":\"#112233\"}", UNKNOWN_OPTION, null);
        rejected(me, "PUT", SETTINGS, settings("\"America/Sao_Paulo\"", "{\"FRIEND_REQUEST\":0}", ""), UNKNOWN_OPTION, null);
        rejected(me, "PUT", SETTINGS, settings("\"America/Sao_Paulo\"", "{\"0\":\"OFF\"}", ""), UNKNOWN_OPTION, null);
        rejected(me, "POST", "/api/account/import", "{\"mode\":0,\"dryRun\":true,\"data\":" + minimalFile() + "}",
                UNKNOWN_OPTION, null);
        assertThat(send("POST", me, "/api/account/import", "{\"mode\":\"MERGE\",\"dryRun\":true,\"data\":" + minimalFile() + "}"))
                .hasStatusOk();
    }

    @Test
    void duplicateKeysAreRejectedAndUnknownFieldsIgnored() {
        String me = registerAndGetBearer();
        rejected(me, "POST", CATEGORIES, "{\"name\":\"Pets\",\"name\":\"Gatos\",\"type\":\"EXPENSE\",\"color\":\"#112233\"}",
                INVALID, "Gatos");
        rejected(me, "PUT", SETTINGS, settings("\"America/Sao_Paulo\"",
                "{\"FRIEND_REQUEST\":\"OFF\",\"FRIEND_REQUEST\":\"DIGEST\"}", ""), INVALID, null);
        rejected(me, "POST", CATEGORIES, "{\"name\":\"Pets\",\"type\":\"EXPENSE\",\"color\":\"#112233\",\"extra\":{\"a\":1,\"a\":2}}",
                INVALID, null);

        MvcTestResult created = send("POST", me, CATEGORIES, """
                {"name":"Pets","type":"EXPENSE","color":"#112233","icon":"gato","nested":{"x":[1,2]}}""");
        assertThat(created).hasStatus(201);
        assertThat(JsonPath.<String>read(body(created), "$.name")).isEqualTo("Pets");
    }

    @Test
    void unsupportedContentTypeIs415InPortuguese() {
        String me = registerAndGetBearer();
        MvcTestResult result = mvc.post().uri(CATEGORIES).header(HttpHeaders.AUTHORIZATION, me)
                .contentType(MediaType.TEXT_PLAIN).content("{\"name\":\"Pets\",\"type\":\"EXPENSE\",\"color\":\"#112233\"}")
                .exchange();
        assertThat(result).hasStatus(415);
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Formato do corpo não suportado.");
        assertThat(body(result)).doesNotContain("text/plain");
        assertThat(result.getResponse().getHeader(HttpHeaders.ACCEPT)).contains("application/json");
    }

    @Test
    void unknownRouteAndWrongMethodInPortuguese() {
        String me = registerAndGetBearer();
        MvcTestResult missing = mvc.get().uri("/api/rota-que-nao-existe").header(HttpHeaders.AUTHORIZATION, me).exchange();
        assertThat(missing).hasStatus(404);
        assertThat(missing).bodyJson().extractingPath("$.detail").isEqualTo("Endereço não encontrado.");
        assertThat(body(missing)).doesNotContain("rota-que-nao-existe");

        MvcTestResult wrongMethod = mvc.patch().uri(CATEGORIES).header(HttpHeaders.AUTHORIZATION, me).exchange();
        assertThat(wrongMethod).hasStatus(405);
        assertThat(wrongMethod).bodyJson().extractingPath("$.detail").isEqualTo("Operação não permitida neste endereço.");
        assertThat(wrongMethod.getResponse().getHeader(HttpHeaders.ALLOW)).contains("GET");

        MvcTestResult publicWrongMethod = mvc.patch().uri("/api/auth/config").header(CSRF, "test").exchange();
        assertThat(publicWrongMethod).hasStatus(405);
        assertThat(publicWrongMethod).bodyJson().extractingPath("$.detail").isEqualTo("Operação não permitida neste endereço.");

        String groupId = JsonPath.read(body(send("POST", me, "/api/groups", "{\"name\":\"Casa\"}")), "$.id");
        assertThat(mvc.get().uri("/api/groups/" + groupId + "/invite-link").header(HttpHeaders.AUTHORIZATION, me).exchange())
                .hasStatus(204);
    }

    @Test
    void realExportStillImports() {
        String alice = registerAndGetBearer("Alice", newUsername());
        String food = categoryId(alice, "EXPENSE", "Alimentação");
        post(alice, "/api/finance/transactions", """
                {"description":"Mercado","type":"EXPENSE","categoryId":"%s","amount":120.5,"date":"%s"}""".formatted(food, day));
        String rent = JsonPath.read(post(alice, "/api/finance/recurring", """
                {"description":"Aluguel","type":"EXPENSE","categoryId":"%s","amount":1500,"dayOfMonth":5,"startMonth":"%s"}"""
                .formatted(categoryId(alice, "EXPENSE", "Moradia"), month)), "$.id");
        assertThat(send("PUT", alice, "/api/finance/recurring/" + rent + "/adjustments/" + month, "{\"amount\":1600.75}"))
                .hasStatusOk();
        post(alice, "/api/tasks", """
                {"title":"Regar plantas","dueDate":"%s","dueTime":"09:30","durationMinutes":15,"reminderMinutes":10,
                 "priority":"HIGH"}""".formatted(LocalDate.now()));
        assertThat(send("PUT", alice, SETTINGS, settings("\"America/Sao_Paulo\"",
                "{\"FRIEND_REQUEST\":\"DIGEST\"}", "\"weeklyEnabled\":true,\"weeklyDay\":5,\"homeCard\":false"))).hasStatusOk();
        assertThat(send("PUT", alice, "/api/users/me/preferences", "{\"sidebarIcons\":true,\"hiddenModules\":[\"FRIENDS\"]}"))
                .hasStatusOk();
        post(alice, "/api/attendance", """
                {"name":"Inglês","color":"#3366ff","weekdays":[2,4],"time":"19:00","durationMinutes":90,
                 "startDate":"%s","endDate":null,"maxAbsences":4,"taskId":null}""".formatted(LocalDate.now().minusDays(14)));
        post(alice, "/api/finance/wallet/cards", """
                {"bank":{"code":"NUBANK"},"nickname":"Roxinho","lastDigits":"4321","closingDay":3,"dueDay":10,
                 "creditLimit":2500.5,"budget":800}""");

        MvcTestResult exported = send("GET", alice, "/api/account/export", null);
        assertThat(exported).hasStatusOk();
        String file = body(exported);
        assertThat(JsonPath.<Integer>read(file, "$.notifications.weeklyDay")).isEqualTo(5);

        String bob = registerAndGetBearer();
        assertThat(send("POST", bob, "/api/account/import", "{\"mode\":\"MERGE\",\"dryRun\":false,\"data\":" + file + "}"))
                .bodyJson().satisfies(json -> {
                    assertThat(json).extractingPath("$.applied").isEqualTo(true);
                    assertThat(json).extractingPath("$.created.transactions").isEqualTo(1);
                    assertThat(json).extractingPath("$.created.recurring").isEqualTo(1);
                    assertThat(json).extractingPath("$.created.adjustments").isEqualTo(1);
                    assertThat(json).extractingPath("$.created.tasks").isEqualTo(1);
                });
        assertThat(send("POST", bob, "/api/account/import", "{\"mode\":\"MERGE\",\"dryRun\":true,\"data\":" + minimalFile() + "}"))
                .hasStatusOk();
    }

    private void rejected(String bearer, String method, String uri, String json, String detail, String notEchoed) {
        MvcTestResult result = send(method, bearer, uri, json);
        assertThat(result).as(json).hasStatus(400);
        assertThat(JsonPath.<String>read(body(result), "$.detail")).as(json).isEqualTo(detail);
        if (notEchoed != null) assertThat(body(result)).as(json).doesNotContain(notEchoed);
    }

    private static String settings(String extra) {
        return settings("\"America/Sao_Paulo\"", "{}", extra);
    }

    private static String settings(String timeZone, String modes, String extra) {
        return """
                {"quietEnabled":false,"quietStart":"22:00","quietEnd":"07:00","digestTime":"08:00","timeZone":%s,"modes":%s%s}"""
                .formatted(timeZone, modes, extra.isEmpty() ? "" : "," + extra);
    }

    /** Arquivo como o do {@code @1}: sem tarefas nem registros dos outros módulos. */
    private String minimalFile() {
        return """
                {"format":"lifepedia/account@1","exportedAt":"2026-01-10T12:00:00-03:00",
                 "profile":{"name":"Fulano Teste","username":"fulano","email":"fulano@exemplo.dev"},
                 "categories":[{"ref":"c1","name":"Feira","type":"EXPENSE","color":"#22AA44"}],
                 "recurring":[{"description":"Academia","type":"EXPENSE","category":"c1","amount":99.9,"dayOfMonth":10,
                   "startMonth":"%s","endMonth":null,"active":true,"notes":null,"adjustments":[]}],
                 "transactions":[{"description":"Feira da semana","type":"EXPENSE","category":"c1","amount":45,"date":"%s",
                   "month":"%s","notes":null}],
                 "groups":[]}""".formatted(month, day, month);
    }
}
