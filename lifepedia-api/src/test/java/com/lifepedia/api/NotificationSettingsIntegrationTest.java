package com.lifepedia.api;

import com.jayway.jsonpath.JsonPath;
import com.lifepedia.api.notification.NotificationService;
import com.lifepedia.api.notification.NotificationType;
import com.lifepedia.api.notification.digest.DailyDigestService;
import com.lifepedia.api.notification.push.PushService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class NotificationSettingsIntegrationTest extends ApiTestSupport {

    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");
    private static final String SETTINGS = "/api/notifications/settings";

    @MockitoBean
    PushService push;

    @Autowired
    NotificationService notifications;

    @Autowired
    DailyDigestService digests;

    @Autowired
    JdbcClient jdbc;

    @Test
    void defaultsKeepTodayBehavior() {
        String alice = registerAndGetBearer("Alice", newUsername());
        String bob = registerAndGetBearer("Bob", newUsername());
        String bobId = userId(bob);

        assertThat(send("GET", bob, SETTINGS, null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.quietEnabled").isEqualTo(false);
            assertThat(json).extractingPath("$.quietStart").isEqualTo("22:00");
            assertThat(json).extractingPath("$.quietEnd").isEqualTo("07:00");
            assertThat(json).extractingPath("$.digestTime").isEqualTo("08:00");
            assertThat(json).extractingPath("$.next.count").asNumber().isEqualTo(0);
            assertThat(json).extractingPath("$.types[?(@.mode != 'IMMEDIATE')]").asArray().isEmpty();
            assertThat(json).extractingPath("$.types[?(@.type == 'DAILY_DIGEST')]").asArray().isEmpty();
            assertThat(json).extractingPath("$.types[?(@.type == 'SYSTEM_MESSAGE')].lock").asArray().containsExactly("ADMIN");
            assertThat(json).extractingPath("$.types[?(@.type == 'INTEGRATION_FAILED')].lock").asArray().containsExactly("ACCOUNT");
            assertThat(json).extractingPath("$.types[?(@.type == 'FRIEND_REQUEST')].module").asArray().containsExactly("FRIENDS");
        });

        requestFriend(alice, bobId);
        assertThat(types(bob)).containsExactly("FRIEND_REQUEST");
        assertThat(JsonPath.<List<Boolean>>read(body(send("GET", bob, "/api/notifications", null)), "$.items[*].held"))
                .containsExactly(false);
        assertThat(unread(bob)).isEqualTo(1);
        verify(push).send(argThat(ids -> ids.contains(UUID.fromString(bobId))), any());
    }

    @Test
    void turnedOffTypeAndHiddenModuleCreateNothing() {
        String alice = registerAndGetBearer();
        String carol = registerAndGetBearer();
        String bob = registerAndGetBearer();
        String bobId = userId(bob);

        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "07:00", "08:00", "America/Sao_Paulo",
                "{\"FRIEND_REQUEST\":\"OFF\"}"))).bodyJson()
                .extractingPath("$.types[?(@.type == 'FRIEND_REQUEST')].mode").asArray().containsExactly("OFF");
        requestFriend(alice, bobId);
        assertThat(types(bob)).isEmpty();
        assertThat(send("GET", bob, "/api/friends/requests/count", null)).bodyJson().extractingPath("$.count").isEqualTo(1);

        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "07:00", "08:00", "America/Sao_Paulo", "{}")))
                .hasStatusOk();
        assertThat(send("PUT", bob, "/api/users/me/preferences", """
                {"sidebarIcons":false,"hiddenModules":["FRIENDS"]}""")).hasStatusOk();
        requestFriend(carol, bobId);
        assertThat(types(bob)).isEmpty();
        verify(push, never()).send(argThat(ids -> ids.contains(UUID.fromString(bobId))), any());

        notifications.notifyAll(List.of(UUID.fromString(bobId)), NotificationType.SYSTEM_MESSAGE, null,
                Map.of("title", "Manutenção", "body", "Sistema fora do ar às 2h."));
        assertThat(types(bob)).containsExactly("SYSTEM_MESSAGE");
    }

    @Test
    void lockedTypesAndInvalidSettingsAreRejected() {
        String bob = registerAndGetBearer();
        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "07:00", "08:00", "America/Sao_Paulo",
                "{\"SYSTEM_MESSAGE\":\"OFF\"}"))).hasStatus(400);
        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "07:00", "08:00", "America/Sao_Paulo",
                "{\"INTEGRATION_FAILED\":\"DIGEST\"}"))).hasStatus(400);
        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "07:00", "08:00", "America/Sao_Paulo",
                "{\"DAILY_DIGEST\":\"OFF\"}"))).hasStatus(400);
        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "07:00", "08:00", "America/Sao_Paulo",
                "{\"QUALQUER_COISA\":\"OFF\"}"))).hasStatus(400).bodyJson().extractingPath("$.detail")
                .isEqualTo("Opção desconhecida na requisição.");
        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "07:00", "08:00", "America/Sao_Paulo",
                "{\"FRIEND_REQUEST\":\"DEPOIS\"}"))).hasStatus(400).bodyJson().extractingPath("$.detail")
                .isEqualTo("Opção desconhecida na requisição.");
        assertThat(send("PUT", bob, SETTINGS, "{\"quietEnabled\": tru")).hasStatus(400).bodyJson()
                .extractingPath("$.detail").isEqualTo("Dados inválidos na requisição.");
        assertThat(send("PUT", bob, SETTINGS, settings(true, "24:00", "07:00", "08:00", "America/Sao_Paulo", "{}")))
                .hasStatus(400);
        assertThat(send("PUT", bob, SETTINGS, settings(true, "22:00", "7:00", "08:00", "America/Sao_Paulo", "{}")))
                .hasStatus(400);
        assertThat(send("PUT", bob, SETTINGS, settings(true, "22:00", "22:00", "08:00", "America/Sao_Paulo", "{}")))
                .hasStatus(400);
        // Início igual ao fim só importa com o silêncio ligado.
        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "22:00", "08:00", "America/Sao_Paulo", "{}")))
                .hasStatusOk();
        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "07:00", "08:00", "Marte/Base", "{}")))
                .hasStatus(400);
        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "07:00", "08:00", "America/Sao_Paulo",
                "{\"SYSTEM_MESSAGE\":\"IMMEDIATE\"}"))).hasStatusOk();
        assertThat(send("GET", bob, SETTINGS, null)).bodyJson()
                .extractingPath("$.types[?(@.mode != 'IMMEDIATE')]").asArray().isEmpty();
        assertThat(mvc.get().uri(SETTINGS).exchange()).hasStatus(401);
    }

    @Test
    void quietHoursCrossMidnightInThePersonsZone() {
        String bob = registerAndGetBearer();
        UUID bobId = UUID.fromString(userId(bob));
        assertThat(send("PUT", bob, SETTINGS, settings(true, "22:00", "07:00", "08:00", "Asia/Tokyo", "{}"))).hasStatusOk();
        LocalDate tomorrow = LocalDate.now(TOKYO).plusDays(1);
        LocalDate past = LocalDate.now(TOKYO).minusDays(3);

        // 23:30 em Tóquio (manhã em São Paulo): guardada até as 07:00 do dia seguinte, sem push.
        notifications.send(List.of(bobId), NotificationType.FRIEND_ACCEPTED, null, null,
                Map.of("actorName", "Noite"), at(tomorrow, 23, 30));
        // 01:00 de dias atrás: o silêncio já acabou, aparece marcada como guardada.
        notifications.send(List.of(bobId), NotificationType.FRIEND_ACCEPTED, null, null,
                Map.of("actorName", "Madrugada"), at(past, 1, 0));
        verify(push, never()).send(argThat(ids -> ids.contains(bobId)), any());
        assertThat(actors(bob)).containsExactly("Madrugada");
        assertThat(JsonPath.<List<Boolean>>read(body(send("GET", bob, "/api/notifications", null)), "$.items[*].held"))
                .containsExactly(true);
        assertThat(unread(bob)).isEqualTo(1);
        assertThat(jdbc.sql("select held_until from notifications where user_id = :id and data->>'actorName' = 'Noite'")
                .param("id", bobId).query(OffsetDateTime.class).single().toInstant()).isEqualTo(at(tomorrow.plusDays(1), 7, 0));

        // Fora do silêncio: na hora, com push.
        notifications.send(List.of(bobId), NotificationType.FRIEND_ACCEPTED, null, null,
                Map.of("actorName", "Tarde"), at(past, 12, 0));
        verify(push).send(argThat(ids -> ids.contains(bobId)), any());
        assertThat(actors(bob)).containsExactlyInAnyOrder("Madrugada", "Tarde");

        // Marcar todas como lidas não mexe na que ainda está guardada.
        assertThat(send("POST", bob, "/api/notifications/read-all", null)).hasStatus(204);
        assertThat(jdbc.sql("select read_at is null from notifications where user_id = :id and data->>'actorName' = 'Noite'")
                .param("id", bobId).query(Boolean.class).single()).isTrue();
    }

    @Test
    void changingTheQuietHoursMovesWhatIsStillHeld() {
        String bob = registerAndGetBearer();
        UUID bobId = UUID.fromString(userId(bob));
        assertThat(send("PUT", bob, SETTINGS, settings(true, "22:00", "07:00", "08:00", "Asia/Tokyo", "{}"))).hasStatusOk();
        LocalDate tomorrow = LocalDate.now(TOKYO).plusDays(1);
        notifications.send(List.of(bobId), NotificationType.FRIEND_ACCEPTED, null, null,
                Map.of("actorName", "Noite"), at(tomorrow, 23, 30));
        assertThat(actors(bob)).isEmpty();

        // Silêncio novo que inclui agora: a guardada passa a esperar o fim novo.
        ZonedDateTime now = ZonedDateTime.now(TOKYO).truncatedTo(ChronoUnit.MINUTES);
        String start = now.minusHours(1).toLocalTime().toString();
        String end = now.plusHours(2).toLocalTime().toString();
        assertThat(send("PUT", bob, SETTINGS, settings(true, start, end, "08:00", "Asia/Tokyo", "{}"))).hasStatusOk();
        assertThat(heldUntil(bobId, "Noite")).isEqualTo(now.plusHours(2).toInstant());
        assertThat(actors(bob)).isEmpty();

        // Sem silêncio: aparece no sino na hora.
        assertThat(send("PUT", bob, SETTINGS, settings(false, start, end, "08:00", "Asia/Tokyo", "{}"))).hasStatusOk();
        assertThat(heldUntil(bobId, "Noite")).isBeforeOrEqualTo(Instant.now());
        assertThat(actors(bob)).containsExactly("Noite");
    }

    @Test
    void dailyDigestGroupsByModuleOnceAndOnlyForTheOwner() {
        String alice = registerAndGetBearer("Alice", newUsername());
        String carol = registerAndGetBearer("Carol", newUsername());
        String bob = registerAndGetBearer("Bob", newUsername());
        UUID bobId = UUID.fromString(userId(bob));
        assertThat(send("PUT", bob, SETTINGS, settings(false, "22:00", "07:00", "08:00", "Asia/Tokyo",
                "{\"FRIEND_REQUEST\":\"DIGEST\",\"DELIVERY_UPDATE\":\"DIGEST\"}"))).hasStatusOk();

        requestFriend(alice, bobId.toString());
        requestFriend(carol, bobId.toString());
        notifications.notify(bobId, NotificationType.DELIVERY_UPDATE, null, null,
                Map.of("deliveryId", UUID.randomUUID().toString(), "name", "Fone novo", "status", "DELIVERED"));
        assertThat(types(bob)).isEmpty();
        assertThat(unread(bob)).isZero();
        verify(push, never()).send(argThat(ids -> ids.contains(bobId)), any());
        assertThat(send("GET", bob, SETTINGS, null)).bodyJson().extractingPath("$.next.count").asNumber().isEqualTo(3);

        LocalDate day = LocalDate.now(TOKYO).plusDays(1);
        digests.run(at(day, 7, 59));
        assertThat(types(bob)).isEmpty();
        digests.run(at(day, 8, 0));
        // Rodar de novo (outra instância ou depois de reiniciar a API) não duplica.
        digests.run(at(day, 8, 1));
        digests.run(at(day, 9, 30));
        assertThat(types(bob)).containsExactly("DAILY_DIGEST");
        assertThat(unread(bob)).isEqualTo(1);
        verify(push).sendEach(argThat(messages -> messages.containsKey(bobId)));
        String list = body(send("GET", bob, "/api/notifications", null));
        assertThat(JsonPath.<String>read(list, "$.items[0].data.count")).isEqualTo("3");
        assertThat(JsonPath.<String>read(list, "$.items[0].data.modules")).isEqualTo("FRIENDS,DELIVERIES");
        assertThat(JsonPath.<String>read(list, "$.items[0].data.day")).isEqualTo(day.toString());
        String digestId = JsonPath.read(list, "$.items[0].id");

        assertThat(send("GET", bob, "/api/notifications/" + digestId + "/digest", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.count").asNumber().isEqualTo(3);
            assertThat(json).extractingPath("$.groups[*].module").asArray().containsExactly("FRIENDS", "DELIVERIES");
            assertThat(json).extractingPath("$.groups[0].items[*].type").asArray()
                    .containsExactly("FRIEND_REQUEST", "FRIEND_REQUEST");
            assertThat(json).extractingPath("$.groups[1].items[0].data.name").isEqualTo("Fone novo");
        });
        assertThat(send("GET", bob, SETTINGS, null)).bodyJson().extractingPath("$.next.count").asNumber().isEqualTo(0);

        // Outra pessoa não abre o resumo; e aviso comum não é resumo.
        assertThat(send("GET", alice, "/api/notifications/" + digestId + "/digest", null)).hasStatus(404);
        assertThat(send("POST", alice, "/api/notifications/" + digestId + "/read", null)).hasStatus(404);
        String bobFriendRequest = jdbc.sql("select id from notifications where user_id = :id and type = 'FRIEND_REQUEST' limit 1")
                .param("id", bobId).query(String.class).single();
        assertThat(send("GET", bob, "/api/notifications/" + bobFriendRequest + "/digest", null)).hasStatus(404);

        // No dia seguinte, sem nada guardado, não sai resumo.
        digests.run(at(day.plusDays(1), 8, 0));
        assertThat(types(bob)).containsExactly("DAILY_DIGEST");
    }

    @Test
    void digestSkipsBlockedAccountsAndSettingsStayPerPerson() {
        String alice = registerAndGetBearer();
        String bob = registerAndGetBearer();
        UUID bobId = UUID.fromString(userId(bob));
        assertThat(send("PUT", bob, SETTINGS, settings(true, "23:00", "06:00", "07:30", "Asia/Tokyo",
                "{\"FRIEND_REQUEST\":\"DIGEST\"}"))).hasStatusOk();
        assertThat(send("GET", alice, SETTINGS, null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.quietEnabled").isEqualTo(false);
            assertThat(json).extractingPath("$.digestTime").isEqualTo("08:00");
            assertThat(json).extractingPath("$.types[?(@.mode != 'IMMEDIATE')]").asArray().isEmpty();
        });

        requestFriend(alice, bobId.toString());
        jdbc.sql("update users set blocked_at = now() where id = :id").param("id", bobId).update();
        LocalDate day = LocalDate.now(TOKYO).plusDays(2);
        digests.run(at(day, 7, 30));
        assertThat(jdbc.sql("select count(*) from notifications where user_id = :id and type = 'DAILY_DIGEST'")
                .param("id", bobId).query(Long.class).single()).isZero();
        assertThat(jdbc.sql("select last_digest_date is null from notification_settings where user_id = :id")
                .param("id", bobId).query(Boolean.class).single()).isTrue();
    }

    @Test
    void storedZoneThatNoLongerExistsFallsBackToTheAppZone() {
        String alice = registerAndGetBearer();
        String bob = registerAndGetBearer();
        UUID bobId = UUID.fromString(userId(bob));
        String appZone = JsonPath.read(body(send("GET", alice, SETTINGS, null)), "$.timeZone");
        ZoneId zone = ZoneId.of(appZone);
        // Silêncio ligado longe de agora (no fuso do app), para o aviso comum chegar na hora.
        int hour = LocalTime.now(zone).getHour();
        String quietStart = String.format("%02d:00", (hour + 6) % 24);
        String quietEnd = String.format("%02d:00", (hour + 7) % 24);
        assertThat(send("PUT", bob, SETTINGS, settings(true, quietStart, quietEnd, "08:00", "Asia/Tokyo",
                "{\"FRIEND_REQUEST\":\"DIGEST\"}"))).hasStatusOk();
        jdbc.sql("update notification_settings set time_zone = 'Marte/Base' where user_id = :id").param("id", bobId).update();

        assertThat(send("GET", bob, SETTINGS, null)).bodyJson().extractingPath("$.timeZone").isEqualTo(appZone);
        requestFriend(alice, bobId.toString());
        notifications.notify(bobId, NotificationType.SYSTEM_MESSAGE, null, null, Map.of("title", "Teste", "body", "Oi"));
        assertThat(types(bob)).containsExactly("SYSTEM_MESSAGE");

        LocalDate day = LocalDate.now(zone).plusDays(3);
        digests.run(day.atTime(8, 0).atZone(zone).toInstant());
        assertThat(jdbc.sql("select count(*) from notifications where user_id = :id and type = 'DAILY_DIGEST'")
                .param("id", bobId).query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void digestPreviewMovesToTheEndOfTheQuietHours() {
        String bob = registerAndGetBearer();
        assertThat(send("PUT", bob, SETTINGS, settings(true, "07:00", "09:30", "08:00", "Asia/Tokyo", "{}"))).hasStatusOk();
        String body = body(send("GET", bob, SETTINGS, null));
        assertThat(JsonPath.<Boolean>read(body, "$.next.quiet")).isTrue();
        assertThat(OffsetDateTime.parse(JsonPath.read(body, "$.next.at")).atZoneSameInstant(TOKYO).toLocalTime())
                .isEqualTo(LocalTime.of(9, 30));

        assertThat(send("PUT", bob, SETTINGS, settings(true, "22:00", "07:00", "08:00", "Asia/Tokyo", "{}"))).hasStatusOk();
        body = body(send("GET", bob, SETTINGS, null));
        assertThat(JsonPath.<Boolean>read(body, "$.next.quiet")).isFalse();
        assertThat(OffsetDateTime.parse(JsonPath.read(body, "$.next.at")).atZoneSameInstant(TOKYO).toLocalTime())
                .isEqualTo(LocalTime.of(8, 0));
    }

    @Test
    void accountExportCarriesTheSettings() {
        String bob = registerAndGetBearer();
        assertThat(send("PUT", bob, SETTINGS, settings(true, "22:30", "06:45", "09:15", "Asia/Tokyo",
                "{\"PRICE_ALERT\":\"DIGEST\",\"DEV_MR_COMMENTED\":\"OFF\",\"TASK_TURN\":\"IMMEDIATE\"}"))).hasStatusOk();
        assertThat(send("GET", bob, "/api/account/export", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.notifications.quietEnabled").isEqualTo(true);
            assertThat(json).extractingPath("$.notifications.quietStart").isEqualTo("22:30");
            assertThat(json).extractingPath("$.notifications.quietEnd").isEqualTo("06:45");
            assertThat(json).extractingPath("$.notifications.digestTime").isEqualTo("09:15");
            assertThat(json).extractingPath("$.notifications.timeZone").isEqualTo("Asia/Tokyo");
            assertThat(json).extractingPath("$.notifications.modes.PRICE_ALERT").isEqualTo("DIGEST");
            assertThat(json).extractingPath("$.notifications.modes.DEV_MR_COMMENTED").isEqualTo("OFF");
            assertThat(json).extractingPath("$.notifications.modes.length()").asNumber().isEqualTo(2);
        });
        String carol = registerAndGetBearer();
        assertThat(send("GET", carol, "/api/account/export", null)).bodyJson().satisfies(json -> {
            assertThat(json).extractingPath("$.notifications.quietEnabled").isEqualTo(false);
            assertThat(json).extractingPath("$.notifications.digestTime").isEqualTo("08:00");
        });
    }

    private void requestFriend(String from, String toId) {
        assertThat(send("POST", from, "/api/friends/requests", "{\"userId\":\"%s\"}".formatted(toId))).hasStatus2xxSuccessful();
    }

    private List<String> types(String bearer) {
        return JsonPath.read(body(send("GET", bearer, "/api/notifications", null)), "$.items[*].type");
    }

    private List<String> actors(String bearer) {
        return JsonPath.read(body(send("GET", bearer, "/api/notifications", null)), "$.items[*].data.actorName");
    }

    private int unread(String bearer) {
        return JsonPath.read(body(send("GET", bearer, "/api/notifications/unread-count", null)), "$.count");
    }

    private Instant heldUntil(UUID userId, String actor) {
        return jdbc.sql("select held_until from notifications where user_id = :id and data->>'actorName' = :actor")
                .param("id", userId).param("actor", actor).query(OffsetDateTime.class).single().toInstant();
    }

    private static Instant at(LocalDate day, int hour, int minute) {
        return day.atTime(hour, minute).atZone(TOKYO).toInstant();
    }

    private static String settings(boolean quiet, String start, String end, String digest, String zone, String modes) {
        return """
                {"quietEnabled":%s,"quietStart":"%s","quietEnd":"%s","digestTime":"%s","timeZone":"%s","modes":%s}"""
                .formatted(quiet, start, end, digest, zone, modes);
    }
}
