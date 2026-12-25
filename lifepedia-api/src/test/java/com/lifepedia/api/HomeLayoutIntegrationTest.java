package com.lifepedia.api;

import com.jayway.jsonpath.JsonPath;
import com.lifepedia.api.planning.LinkPreviewService;
import com.lifepedia.api.planning.PriceReferenceService;
import com.lifepedia.api.shared.net.SafeHttpClient;
import com.lifepedia.api.shared.net.SafeHttpClient.FetchException;
import com.lifepedia.api.user.HomeCard;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class HomeLayoutIntegrationTest extends ApiTestSupport {

    private static final String LAYOUT = "/api/users/me/home-layout";
    private static final String SETTINGS = "/api/notifications/settings";
    private static final List<String> DEFAULT = Arrays.stream(HomeCard.values()).map(Enum::name).toList();

    @MockitoBean
    SafeHttpClient http;

    @MockitoBean
    PriceReferenceService references;

    @MockitoBean
    LinkPreviewService stores;

    @Autowired
    PostgreSQLContainer postgres;

    @BeforeEach
    void noNetwork() throws FetchException {
        when(references.findProductUrl(anyString())).thenReturn(Optional.empty());
        doThrow(new FetchException("Fora do teste.")).when(http).get(any(), anyString(), anyInt(), any());
    }

    @Test
    void defaultOrderIsTheCurrentOneAndSavedLayoutIsCompletedPerAccount() {
        String alice = registerAndGetBearer();
        String bob = registerAndGetBearer();
        assertThat(send("GET", alice, "/api/users/me", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.preferences.homeLayout.order").asArray().containsExactlyElementsOf(DEFAULT);
            assertThat(json).extractingPath("$.preferences.homeLayout.hidden").asArray().isEmpty();
            assertThat(json).extractingPath("$.preferences.homeLayout.custom").isEqualTo(false);
        });

        MvcTestResult saved = send("PUT", alice, LAYOUT, """
                {"order":["FINANCE","PRICES","TASKS"],"hidden":["NOTES","ARCHITECTURE","NOTES"]}""");
        assertThat(saved).hasStatusOk();
        String body = body(saved);
        List<String> expected = new ArrayList<>(List.of("FINANCE", "PRICES", "TASKS"));
        DEFAULT.stream().filter(c -> !expected.contains(c)).forEach(expected::add);
        assertThat(JsonPath.<List<String>>read(body, "$.preferences.homeLayout.order")).containsExactlyElementsOf(expected);
        assertThat(JsonPath.<List<String>>read(body, "$.preferences.homeLayout.hidden")).containsExactly("NOTES", "ARCHITECTURE");
        assertThat(JsonPath.<Boolean>read(body, "$.preferences.homeLayout.custom")).isTrue();

        assertThat(send("GET", bob, "/api/users/me", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.preferences.homeLayout.order").asArray().containsExactlyElementsOf(DEFAULT);
            assertThat(json).extractingPath("$.preferences.homeLayout.custom").isEqualTo(false);
        });

        assertThat(send("PUT", alice, "/api/users/me/preferences", """
                {"sidebarIcons":true,"hiddenModules":["PRICES"]}""")).bodyJson()
                .extractingPath("$.preferences.homeLayout.hidden").asArray().containsExactly("NOTES", "ARCHITECTURE");
        assertThat(send("PUT", alice, LAYOUT, "{\"order\":[],\"hidden\":[]}")).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.preferences.homeLayout.order").asArray().containsExactlyElementsOf(DEFAULT);
            assertThat(json).extractingPath("$.preferences.homeLayout.custom").isEqualTo(false);
            assertThat(json).extractingPath("$.preferences.hiddenModules").asArray().containsExactly("PRICES");
        });
    }

    @Test
    void parallelWritesKeepEachChange() throws Exception {
        String alice = registerAndGetBearer();
        String zone = JsonPath.read(body(send("GET", alice, SETTINGS, null)), "$.timeZone");
        String password = "segredo123";
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            for (int round = 0; round < 12; round++) {
                assertThat(send("PUT", alice, LAYOUT, "{\"order\":[],\"hidden\":[]}")).hasStatusOk();
                assertThat(send("PUT", alice, SETTINGS, settings(zone, true))).hasStatusOk();
                assertThat(send("PUT", alice, "/api/users/me/preferences", "{\"sidebarIcons\":false,\"hiddenModules\":[]}"))
                        .hasStatusOk();
                String next = round % 2 == 0 ? "segredo456" : "segredo123";
                String change = "{\"currentPassword\":\"%s\",\"newPassword\":\"%s\"}".formatted(password, next);
                CountDownLatch start = new CountDownLatch(1);
                List<Future<Integer>> results = List.of(
                        pool.submit(() -> status(start, alice, LAYOUT, "{\"order\":%s,\"hidden\":[]}".formatted(notesFirst()))),
                        pool.submit(() -> status(start, alice, SETTINGS, settings(zone, false))),
                        pool.submit(() -> status(start, alice, "/api/users/me/preferences",
                                "{\"sidebarIcons\":true,\"hiddenModules\":[\"DEV\"]}")),
                        pool.submit(() -> status(start, alice, "/api/users/me/password", change)));
                start.countDown();
                for (Future<Integer> result : results) assertThat(result.get(30, TimeUnit.SECONDS)).isBetween(200, 299);
                password = next;
                assertThat(send("GET", alice, "/api/users/me", null)).bodyJson().satisfies(json -> {
                    assertThat(json).extractingPath("$.preferences.homeLayout.order[0]").isEqualTo("NOTES");
                    assertThat(json).extractingPath("$.preferences.homeLayout.hidden").asArray().containsExactly("DAY_DIGEST");
                    assertThat(json).extractingPath("$.preferences.sidebarIcons").isEqualTo(true);
                    assertThat(json).extractingPath("$.preferences.hiddenModules").asArray().containsExactly("DEV");
                });
            }
        } finally {
            pool.shutdownNow();
        }
        assertThat(send("PUT", alice, "/api/users/me/password", "{\"currentPassword\":\"%s\",\"newPassword\":\"segredo789\"}"
                .formatted(password))).hasStatus2xxSuccessful();
    }

    @Test
    void unknownOrRepeatedCardsAreRefused() {
        String alice = registerAndGetBearer();
        assertThat(send("PUT", alice, LAYOUT, "{\"order\":[\"TASKS\",\"CARTAO_FALSO\"],\"hidden\":[]}")).hasStatus(400)
                .bodyJson().extractingPath("$.detail").isEqualTo("Cartão do Início desconhecido. Recarregue a página e tente de novo.");
        assertThat(send("PUT", alice, LAYOUT, "{\"order\":[],\"hidden\":[\"tasks\"]}")).hasStatus(400);
        assertThat(send("PUT", alice, LAYOUT, "{\"order\":[\"TASKS\",\"TASKS\"],\"hidden\":[]}")).hasStatus(400)
                .bodyJson().extractingPath("$.detail").isEqualTo("Cartão repetido na ordem do Início.");
        assertThat(send("PUT", alice, LAYOUT, "{\"order\":[]}")).hasStatus(400);
        assertThat(send("PUT", alice, LAYOUT, "{\"order\":[\"\"],\"hidden\":[]}")).hasStatus(400);
        String many = String.join(",", Collections.nCopies(41, "\"TASKS\""));
        assertThat(send("PUT", alice, LAYOUT, "{\"order\":[" + many + "],\"hidden\":[]}")).hasStatus(400);
        assertThat(send("GET", alice, "/api/users/me", null)).bodyJson()
                .extractingPath("$.preferences.homeLayout.custom").isEqualTo(false);
        assertThat(mvc.put().uri(LAYOUT).header(CSRF, "test").contentType("application/json")
                .content("{\"order\":[],\"hidden\":[]}").exchange()).hasStatus(401);
    }

    @Test
    void dayCardFollowsTheLayoutAndTheOldNotificationField() {
        String alice = registerAndGetBearer();
        String zone = JsonPath.read(body(send("GET", alice, SETTINGS, null)), "$.timeZone");
        assertThat(send("PUT", alice, SETTINGS, settings(zone, false))).bodyJson().extractingPath("$.homeCard").isEqualTo(false);
        assertThat(send("GET", alice, "/api/users/me", null)).bodyJson()
                .extractingPath("$.preferences.homeLayout.hidden").asArray().containsExactly("DAY_DIGEST");
        assertThat(send("GET", alice, "/api/digest/today", null)).bodyJson().extractingPath("$.homeCard").isEqualTo(false);

        assertThat(send("PUT", alice, SETTINGS, """
                {"quietEnabled":false,"quietStart":"22:00","quietEnd":"07:00","digestTime":"08:00","timeZone":"%s","modes":{}}"""
                .formatted(zone))).bodyJson().extractingPath("$.homeCard").isEqualTo(false);

        assertThat(send("PUT", alice, LAYOUT, "{\"order\":%s,\"hidden\":[]}".formatted(notesFirst()))).hasStatusOk();
        assertThat(send("GET", alice, SETTINGS, null)).bodyJson().extractingPath("$.homeCard").isEqualTo(true);
        assertThat(send("GET", alice, "/api/digest/today", null)).bodyJson().extractingPath("$.homeCard").isEqualTo(true);

        assertThat(send("PUT", alice, LAYOUT, "{\"order\":%s,\"hidden\":[\"DAY_DIGEST\",\"DEV\"]}".formatted(notesFirst()))).hasStatusOk();
        assertThat(send("GET", alice, SETTINGS, null)).bodyJson().extractingPath("$.homeCard").isEqualTo(false);
        assertThat(send("PUT", alice, SETTINGS, settings(zone, true))).hasStatusOk();
        assertThat(send("GET", alice, "/api/users/me", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.preferences.homeLayout.hidden").asArray().containsExactly("DEV");
            assertThat(json).extractingPath("$.preferences.homeLayout.order[0]").isEqualTo("NOTES");
        });

        assertThat(send("GET", alice, "/api/account/export", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.format").isEqualTo("lifepedia/account@16");
            assertThat(json).extractingPath("$.profile.preferences.homeLayout.order[0]").isEqualTo("NOTES");
            assertThat(json).extractingPath("$.profile.preferences.homeLayout.hidden").asArray().containsExactly("DEV");
            assertThat(json).extractingPath("$.notifications.homeCard").isEqualTo(true);
        });

        String exported = body(send("GET", alice, "/api/account/export", null))
                .replaceFirst("\"homeLayout\":\\{[^}]*}", "\"homeLayout\":{\"order\":[\"CARTAO_FUTURO\"],\"hidden\":[\"CARTAO_FUTURO\"]}");
        assertThat(exported).contains("CARTAO_FUTURO");
        assertThat(send("POST", registerAndGetBearer(), "/api/account/import",
                "{\"mode\":\"MERGE\",\"dryRun\":true,\"data\":" + exported + "}")).hasStatusOk();
    }

    @Test
    void migrationKeepsTheDayCardOffForWhoTurnedItOff() {
        String db = "home_layout_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        JdbcTemplate admin = jdbc(postgres.getJdbcUrl());
        admin.execute("create database " + db);
        try {
            String url = postgres.getJdbcUrl().replaceFirst("/[^/?]+(\\?|$)", "/" + db + "$1");
            migrate(url, "51");
            JdbcTemplate jdbc = jdbc(url);
            UUID off = user(jdbc, "Ana");
            UUID on = user(jdbc, "Bruno");
            UUID none = user(jdbc, "Carla");
            jdbc.update("insert into notification_settings (user_id, home_card) values (?, false)", off);
            jdbc.update("insert into notification_settings (user_id, home_card) values (?, true)", on);

            migrate(url, "52");
            assertThat(hidden(jdbc, off)).isEqualTo("DAY_DIGEST");
            assertThat(hidden(jdbc, on)).isEmpty();
            assertThat(hidden(jdbc, none)).isEmpty();
            assertThat(jdbc.queryForObject("select home_order from users where id = ?", String.class, off)).isEmpty();
            assertThat(jdbc.queryForObject("""
                    select count(*) from information_schema.columns
                    where table_name = 'notification_settings' and column_name = 'home_card'""", Integer.class)).isZero();
        } finally {
            admin.execute("drop database if exists " + db + " with (force)");
        }
    }

    @Test
    void newCardsReadOnlyThePersonData() {
        String alice = registerAndGetBearer();
        String bob = registerAndGetBearer();
        String watch = JsonPath.read(post(alice, "/api/prices", """
                {"name":"Cafeteira Inventada X1","price":{"store":"Loja Fictícia","price":349.90}}"""), "$.watch.id");
        String project = JsonPath.read(post(alice, "/api/architecture/projects", """
                {"name":"Casa de Exemplo","latitude":-5.8,"northDegrees":0}"""), "$.id");

        assertThat(send("GET", alice, "/api/prices", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$[0].name").isEqualTo("Cafeteira Inventada X1");
            assertThat(json).extractingPath("$[0].bestPrice").isEqualTo(349.9);
            assertThat(json).extractingPath("$[0].bestStore").isEqualTo("Loja Fictícia");
        });
        assertThat(send("GET", alice, "/api/architecture/projects", null)).bodyJson()
                .extractingPath("$.owned[0].name").isEqualTo("Casa de Exemplo");

        assertThat(send("GET", bob, "/api/prices", null)).bodyJson().extractingPath("$").asArray().isEmpty();
        assertThat(send("GET", bob, "/api/architecture/projects", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.owned").asArray().isEmpty();
            assertThat(json).extractingPath("$.shared").asArray().isEmpty();
        });
        assertThat(send("GET", bob, "/api/prices/" + watch, null)).hasStatus(404);
        assertThat(send("GET", bob, "/api/architecture/projects/" + project, null)).hasStatus(404);
    }

    private int status(CountDownLatch start, String bearer, String uri, String json) throws InterruptedException {
        start.await();
        return send("PUT", bearer, uri, json).getResponse().getStatus();
    }

    private static String notesFirst() {
        List<String> order = new ArrayList<>(List.of("NOTES"));
        DEFAULT.stream().filter(c -> !c.equals("NOTES")).forEach(order::add);
        return json(order);
    }

    private static String json(List<String> names) {
        return names.stream().map(n -> "\"" + n + "\"").collect(Collectors.joining(",", "[", "]"));
    }

    private void migrate(String url, String target) {
        Flyway.configure().dataSource(url, postgres.getUsername(), postgres.getPassword())
                .locations("classpath:db/migration").target(target).load().migrate();
    }

    private JdbcTemplate jdbc(String url) {
        return new JdbcTemplate(new DriverManagerDataSource(url, postgres.getUsername(), postgres.getPassword()));
    }

    private static UUID user(JdbcTemplate jdbc, String name) {
        UUID id = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now();
        jdbc.update("insert into users (id, name, email, created_at, updated_at) values (?, ?, ?, ?, ?)",
                id, name, id + "@exemplo.dev", now, now);
        return id;
    }

    private static String hidden(JdbcTemplate jdbc, UUID id) {
        return jdbc.queryForObject("select home_hidden from users where id = ?", String.class, id);
    }

    private static String settings(String zone, boolean homeCard) {
        return """
                {"quietEnabled":false,"quietStart":"22:00","quietEnd":"07:00","digestTime":"08:00","timeZone":"%s",
                 "modes":{},"homeCard":%s}""".formatted(zone, homeCard);
    }
}
