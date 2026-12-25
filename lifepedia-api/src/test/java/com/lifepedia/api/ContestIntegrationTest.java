package com.lifepedia.api;

import com.jayway.jsonpath.JsonPath;
import com.lifepedia.api.auth.GoogleTokenVerifier;
import com.lifepedia.api.shared.ai.GeminiClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/** Concursos: base do admin (importar, gerar, revisar, limites), treino, discursiva com IA, simulado, revisão, plano e isolamento. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class ContestIntegrationTest extends ApiTestSupport {

    private static final String EXAM = """
            {"prova":{"nome":"Analista - Teste %1$s","ano":2024,"banca":{"sigla":"FGV","nome":"Fundação Getulio Vargas"},
              "orgao":{"sigla":"TJT","nome":"Tribunal de Teste"},"cargo":"Analista de Sistemas %1$s",
              "urlProva":"https://exemplo.dev/prova.pdf","urlGabarito":"https://exemplo.dev/gabarito.pdf"},
             "questoes":[
              {"numero":1,"tipo":"MULTIPLA_ESCOLHA","disciplina":"Banco de Dados %1$s","assuntos":["Normalização"],
               "enunciado":"Qual forma normal elimina dependências transitivas? %1$s",
               "alternativas":[{"letra":"A","texto":"1FN"},{"letra":"B","texto":"2FN"},{"letra":"C","texto":"3FN"}],
               "gabarito":"C","explicacao":"A 3FN remove dependências transitivas."},
              {"numero":2,"tipo":"MULTIPLA_ESCOLHA","disciplina":"Banco de Dados %1$s","assuntos":["SQL"],
               "enunciado":"Qual comando remove linhas de uma tabela? %1$s",
               "alternativas":[{"letra":"A","texto":"DELETE"},{"letra":"B","texto":"DROP"}],"gabarito":"A","dificuldade":"FACIL"},
              {"numero":3,"tipo":"MULTIPLA_ESCOLHA","disciplina":"Banco de Dados %1$s","enunciado":"Questão anulada %1$s",
               "alternativas":[{"letra":"A","texto":"x"},{"letra":"B","texto":"y"}],"gabarito":"X"},
              {"numero":4,"tipo":"MULTIPLA_ESCOLHA","disciplina":"Banco de Dados %1$s","enunciado":"Sem gabarito válido %1$s",
               "alternativas":[{"letra":"A","texto":"x"},{"letra":"B","texto":"y"}],"gabarito":"E"}]}""";
    private static final String ORIGINAL = """
            {"fonte":"Questão inédita - TechConcursos","questoes":[
              {"tipo":"CERTO_ERRADO","disciplina":"Banco de Dados %1$s","assuntos":["Transações"],
               "enunciado":"Atomicidade garante que a transação é tudo ou nada. %1$s","gabarito":"C"},
              {"tipo":"DISCURSIVA","disciplina":"Banco de Dados %1$s","enunciado":"Explique ACID. %1$s",
               "padraoResposta":"Atomicidade, consistência, isolamento e durabilidade.",
               "criterios":[{"nome":"Conceitos","pontos":10},{"nome":"Exemplos","pontos":5}],"linhas":20}]}""";

    @MockitoBean
    GeminiClient gemini;

    @MockitoBean
    GoogleTokenVerifier google;

    @Test
    void adminBuildsTheBaseAndPeopleStudy() {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        String discipline = "Banco de Dados " + tag;
        String admin = fixedAdmin();
        String alice = registerAndGetBearer();
        String bob = registerAndGetBearer();
        mockAi(discipline);

        assertThat(send("GET", alice, "/api/admin/contests/settings", null)).hasStatus(403);
        assertThat(mvc.get().uri("/api/contests/summary").exchange()).hasStatus(401);

        String files = "{\"files\":[%s,%s],\"dryRun\":%s}".formatted(EXAM.formatted(tag), ORIGINAL.formatted(tag), "%s");
        String preview = body(send("POST", admin, "/api/admin/contests/import", files.formatted("true")));
        assertThat(JsonPath.<Integer>read(preview, "$.created")).isEqualTo(5);
        assertThat(JsonPath.<Integer>read(preview, "$.exams")).isEqualTo(1);
        assertThat(JsonPath.<List<String>>read(preview, "$.warnings")).anyMatch(w -> w.contains("gabarito"));
        assertThat(JsonPath.<Integer>read(body(send("GET", alice, "/api/contests/questions?discipline=" + discipline, null)),
                "$.totalItems")).isZero();
        String imported = body(send("POST", admin, "/api/admin/contests/import", files.formatted("false")));
        assertThat(JsonPath.<Integer>read(imported, "$.created")).isEqualTo(5);
        String again = body(send("POST", admin, "/api/admin/contests/import", files.formatted("false")));
        assertThat(JsonPath.<Integer>read(again, "$.created")).isZero();
        assertThat(JsonPath.<Integer>read(again, "$.updated")).isEqualTo(5);

        String list = body(send("GET", alice, "/api/contests/questions?discipline=" + discipline + "&sort=exam", null));
        assertThat(JsonPath.<Integer>read(list, "$.totalItems")).isEqualTo(4);
        assertThat(list).doesNotContain("\"explanation\"").doesNotContain("3FN remove");
        String normalization = JsonPath.<List<String>>read(list, "$.items[?(@.number == 1)].id").getFirst();
        assertThat(JsonPath.<List<String>>read(list, "$.items[?(@.number == 1)].exam.board")).containsExactly("FGV");
        assertThat(JsonPath.<List<String>>read(list, "$.items[?(@.number == 2)].difficulty")).containsExactly("EASY");
        String trueFalse = JsonPath.<List<String>>read(list, "$.items[?(@.kind == 'TRUE_FALSE')].id").getFirst();
        String essay = JsonPath.<List<String>>read(list, "$.items[?(@.kind == 'ESSAY')].id").getFirst();
        assertThat(JsonPath.<List<String>>read(list, "$.items[?(@.kind == 'ESSAY')].origin")).containsExactly("ORIGINAL");

        assertThat(send("POST", alice, "/api/contests/questions/" + trueFalse + "/answer", "{\"answer\":\"A\"}")).hasStatus(400);
        assertThat(send("POST", alice, "/api/contests/questions/" + normalization + "/answer", "{\"answer\":\"E\"}")).hasStatus(400);
        String wrong = body(send("POST", alice, "/api/contests/questions/" + normalization + "/answer", "{\"answer\":\"A\"}"));
        assertThat(JsonPath.<Boolean>read(wrong, "$.correct")).isFalse();
        assertThat(JsonPath.<String>read(wrong, "$.reveal.answer")).isEqualTo("C");
        assertThat(JsonPath.<String>read(wrong, "$.reviewDue")).isNotNull();
        assertThat(JsonPath.<Integer>read(wrong, "$.reveal.distribution.A")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(body(send("GET", alice, "/api/contests/questions?mine=WRONG&discipline=" + discipline, null)),
                "$.totalItems")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(body(send("GET", bob, "/api/contests/questions?mine=WRONG&discipline=" + discipline, null)),
                "$.totalItems")).isZero();
        String detail = body(send("GET", alice, "/api/contests/questions/" + normalization, null));
        assertThat(JsonPath.<Boolean>read(detail, "$.question.mine.lastCorrect")).isFalse();
        assertThat(JsonPath.<String>read(detail, "$.reveal.explanation")).contains("3FN");
        assertThat(JsonPath.<Object>read(body(send("GET", bob, "/api/contests/questions/" + normalization, null)), "$.reveal")).isNull();

        String settings = "{\"essayDayLimit\":%d,\"essayMonthLimit\":%d}";
        assertThat(send("PUT", admin, "/api/admin/contests/settings", settings.formatted(1, 20))).hasStatusOk();
        String text = "{\"text\":\"Atomicidade: tudo ou nada. Consistência, isolamento e durabilidade garantem a transação.\"}";
        String corrected = body(send("POST", alice, "/api/contests/questions/" + essay + "/essay", text));
        assertThat(JsonPath.<Double>read(corrected, "$.essay.score")).isEqualTo(11.5);
        assertThat(JsonPath.<Integer>read(corrected, "$.quota.dayUsed")).isEqualTo(1);
        assertThat(JsonPath.<String>read(corrected, "$.reveal.expectedAnswer")).contains("Atomicidade");
        assertThat(send("POST", alice, "/api/contests/questions/" + essay + "/essay", text)).hasStatus(429);
        assertThat(send("POST", admin, "/api/contests/questions/" + essay + "/essay", text)).hasStatusOk();
        assertThat(send("POST", admin, "/api/contests/questions/" + essay + "/essay", text)).hasStatusOk();
        assertThat(JsonPath.<Boolean>read(body(send("GET", admin, "/api/contests/questions/" + essay, null)),
                "$.quota.unlimited")).isTrue();
        assertThat(send("PUT", admin, "/api/admin/contests/settings", settings.formatted(4, 20))).hasStatusOk();

        String generated = body(send("POST", admin, "/api/admin/contests/generate", """
                {"kind":"MULTIPLE_CHOICE","discipline":"%s","subject":"Índices","difficulty":"HARD","board":"FGV","count":2}"""
                .formatted(discipline)));
        assertThat(JsonPath.<Integer>read(generated, "$.created")).isEqualTo(1);
        String drafts = body(send("GET", admin, "/api/admin/contests/questions?status=DRAFT&discipline=" + discipline, null));
        String draft = JsonPath.read(drafts, "$.items[0].question.id");
        assertThat(JsonPath.<String>read(drafts, "$.items[0].question.origin")).isEqualTo("GENERATED");
        assertThat(JsonPath.<String>read(drafts, "$.items[0].question.difficulty")).isEqualTo("HARD");
        assertThat(send("GET", alice, "/api/contests/questions/" + draft, null)).hasStatus(404);
        assertThat(send("PUT", admin, "/api/admin/contests/questions/" + draft + "/status", "{\"status\":\"PUBLISHED\"}")).hasStatusOk();
        assertThat(send("GET", alice, "/api/contests/questions/" + draft, null)).hasStatusOk();

        assertThat(JsonPath.<List<String>>read(body(send("GET", alice, "/api/contests/models", null)), "$[*].name"))
                .anyMatch(n -> n.contains("TJ-RN"));
        assertThat(JsonPath.<Integer>read(body(send("GET", alice, "/api/contests/options", null)), "$.essays")).isGreaterThanOrEqualTo(8);

        String attempt = post(alice, "/api/contests/attempts", """
                {"name":"Treino","blocks":[{"disciplines":["%s"],"count":10}],"essays":1,"durationMinutes":30,"onlyNew":false}"""
                .formatted(discipline));
        String attemptId = JsonPath.read(attempt, "$.id");
        assertThat(JsonPath.<List<String>>read(attempt, "$.warnings")).anyMatch(w -> w.contains("Faltaram"));
        assertThat(attempt).doesNotContain("3FN remove");
        List<String> objectives = JsonPath.read(attempt, "$.items[?(@.question.kind != 'ESSAY')].id");
        String essayItem = JsonPath.<List<String>>read(attempt, "$.items[?(@.question.kind == 'ESSAY')].id").getFirst();
        assertThat(send("GET", bob, "/api/contests/attempts/" + attemptId, null)).hasStatus(404);

        // Simulado em andamento: gabarito fechado para as questões dele (pedir, responder fora ou corrigir fora); para os outros não.
        String inAttempt = JsonPath.<List<String>>read(attempt, "$.items[?(@.question.kind == 'MULTIPLE_CHOICE')].question.id").getFirst();
        String lockedDetail = body(send("GET", alice, "/api/contests/questions/" + inAttempt + "?reveal=true", null));
        assertThat(JsonPath.<Object>read(lockedDetail, "$.reveal")).isNull();
        assertThat(JsonPath.<Boolean>read(lockedDetail, "$.revealLocked")).isTrue();
        assertThat(JsonPath.<String>read(lockedDetail, "$.question.mine.lockedAttemptId")).isEqualTo(attemptId);
        String lockedList = body(send("GET", alice, "/api/contests/questions?size=100&discipline=" + discipline, null));
        assertThat(JsonPath.<List<String>>read(lockedList, "$.items[?(@.id == '" + inAttempt + "')].mine.lockedAttemptId"))
                .containsExactly(attemptId);
        assertThat(JsonPath.<List<Object>>read(body(send("GET", bob, "/api/contests/questions?size=100&discipline=" + discipline, null)),
                "$.items[?(@.id == '" + inAttempt + "')].mine.lockedAttemptId")).containsOnlyNulls();
        // Link do gabarito oficial fora da lista e do detalhe enquanto o simulado vale; a prova continua.
        String lockedWithExam = "$.items[?(@.mine.lockedAttemptId == '" + attemptId + "' && @.exam)]";
        assertThat(JsonPath.<List<Object>>read(lockedList, lockedWithExam + ".exam.examUrl")).isNotEmpty()
                .containsOnly("https://exemplo.dev/prova.pdf");
        assertThat(JsonPath.<List<Object>>read(lockedList, lockedWithExam + ".exam.answersUrl")).containsOnlyNulls();
        String lockedExamId = JsonPath.<List<String>>read(lockedList, lockedWithExam + ".id").getFirst();
        assertThat(JsonPath.<Object>read(body(send("GET", alice, "/api/contests/questions/" + lockedExamId, null)),
                "$.question.exam.answersUrl")).isNull();
        assertThat(JsonPath.<String>read(body(send("GET", bob, "/api/contests/questions/" + lockedExamId, null)),
                "$.question.exam.answersUrl")).isEqualTo("https://exemplo.dev/gabarito.pdf");
        assertThat(send("POST", alice, "/api/contests/questions/" + inAttempt + "/answer", "{\"answer\":\"A\"}")).hasStatus(409);
        String essayInAttempt = JsonPath.<List<String>>read(attempt, "$.items[?(@.question.kind == 'ESSAY')].question.id").getFirst();
        assertThat(send("POST", alice, "/api/contests/questions/" + essayInAttempt + "/essay", text)).hasStatus(409);
        assertThat(JsonPath.<Boolean>read(body(send("GET", bob, "/api/contests/questions/" + inAttempt + "?reveal=true", null)),
                "$.revealLocked")).isFalse();
        for (String itemId : objectives) {
            String item = body(send("GET", alice, "/api/contests/attempts/" + attemptId, null));
            String kind = JsonPath.<List<String>>read(item, "$.items[?(@.id == '" + itemId + "')].question.kind").getFirst();
            String answer = kind.equals("TRUE_FALSE") ? "C" : "A";
            assertThat(send("PUT", alice, "/api/contests/attempts/" + attemptId + "/items/" + itemId,
                    "{\"answer\":\"" + answer + "\",\"marked\":true}")).hasStatusOk();
        }
        assertThat(send("PUT", alice, "/api/contests/attempts/" + attemptId + "/items/" + essayItem,
                "{\"essayText\":\"Atomicidade, consistência, isolamento e durabilidade: cada uma explicada com exemplo de transação.\"}"))
                .hasStatusOk();
        assertThat(send("POST", alice, "/api/contests/attempts/" + attemptId + "/items/" + essayItem + "/correct", null)).hasStatus(409);
        String finished = body(send("POST", alice, "/api/contests/attempts/" + attemptId + "/finish", null));
        assertThat(JsonPath.<Boolean>read(body(send("GET", alice, "/api/contests/questions/" + inAttempt + "?reveal=true", null)),
                "$.revealLocked")).isFalse();
        assertThat(JsonPath.<String>read(finished, "$.finishedAt")).isNotNull();
        assertThat(JsonPath.<Integer>read(finished, "$.result.total")).isEqualTo(objectives.size());
        assertThat(JsonPath.<Object>read(finished, "$.result.passed")).isNull();
        assertThat(send("PUT", alice, "/api/contests/attempts/" + attemptId + "/items/" + essayItem, "{\"marked\":false}")).hasStatus(409);
        String withEssay = body(send("POST", alice, "/api/contests/attempts/" + attemptId + "/items/" + essayItem + "/correct", null));
        assertThat(JsonPath.<Integer>read(withEssay, "$.result.essaysCorrected")).isEqualTo(1);
        assertThat(JsonPath.<List<String>>read(withEssay, "$.items[?(@.id == '" + essayItem + "')].reveal.expectedAnswer")).isNotEmpty();

        String stats = body(send("GET", alice, "/api/contests/stats?days=30", null));
        assertThat(JsonPath.<Integer>read(stats, "$.answered")).isGreaterThanOrEqualTo(objectives.size() + 1);
        assertThat(JsonPath.<Integer>read(stats, "$.streak")).isEqualTo(1);
        assertThat(JsonPath.<List<Object>>read(stats, "$.weeks")).hasSize(12);
        assertThat(JsonPath.<Integer>read(body(send("GET", alice, "/api/contests/reviews", null)), "$.upcoming")).isGreaterThanOrEqualTo(1);
        assertThat(JsonPath.<Integer>read(body(send("GET", alice, "/api/contests/attempts", null)), "$.totalItems")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(body(send("GET", bob, "/api/contests/attempts", null)), "$.totalItems")).isZero();

        assertThat(send("GET", alice, "/api/contests/plan", null)).hasStatus(204);
        assertThat(send("PUT", alice, "/api/contests/plan", "{\"name\":\"TJ-RN\",\"dailyGoal\":20,\"disciplines\":[]}")).hasStatus(400);
        String plan = body(send("PUT", alice, "/api/contests/plan", """
                {"name":"TJ-RN 2027","examDate":"2030-05-10","dailyGoal":20,
                 "disciplines":[{"name":"%s","weight":2},{"name":"Língua Portuguesa","weight":1}]}""".formatted(discipline)));
        assertThat(JsonPath.<Integer>read(plan, "$.week[0].target")).isEqualTo(93);
        assertThat(JsonPath.<Integer>read(plan, "$.week[0].done")).isGreaterThanOrEqualTo(1);
        assertThat(JsonPath.<Integer>read(body(send("POST", alice, "/api/contests/plan/tasks", null)), "$.created")).isEqualTo(2);
        assertThat(send("POST", alice, "/api/contests/plan/tasks", null)).hasStatus(409);
        assertThat(JsonPath.<String>read(body(send("GET", alice, "/api/contests/summary", null)), "$.plan.name")).isEqualTo("TJ-RN 2027");

        assertThat(send("GET", alice, "/api/account/export", null)).bodyJson()
                .extractingPath("$.contests.plan.name").isEqualTo("TJ-RN 2027");
        assertThat(send("DELETE", bob, "/api/contests/attempts/" + attemptId, null)).hasStatus(404);
        assertThat(send("DELETE", alice, "/api/contests/attempts/" + attemptId, null)).hasStatus(204);
    }

    private void mockAi(String discipline) {
        when(gemini.enabled()).thenReturn(true);
        try {
            when(gemini.generateJson(anyString(), anyList())).thenAnswer(invocation -> {
                String prompt = invocation.getArgument(0);
                if (prompt.contains("examinador")) {
                    return """
                            {"criterios":[{"nome":"Conceitos","nota":8.6},{"nome":"Exemplos","nota":3}],
                             "pontosFortes":["Citou as quatro propriedades"],"faltou":["Exemplo de isolamento"],"resumo":"Bom."}""";
                }
                return """
                        {"questoes":[{"tipo":"MULTIPLA_ESCOLHA","disciplina":"outra","assuntos":["Índices"],
                          "enunciado":"Índice B-tree serve para? %s",
                                  "alternativas":[{"letra":"A","texto":"Busca"},{"letra":"B","texto":"Backup"}],
                          "gabarito":"A","explicacao":"B-tree acelera buscas."},
                          {"tipo":"CERTO_ERRADO","disciplina":"x","enunciado":"Tipo errado","gabarito":"C"}]}""".formatted(discipline);
            });
        } catch (GeminiClient.AiException e) {
            throw new IllegalStateException(e);
        }
    }

    private String fixedAdmin() {
        return fixedAdmin(google);
    }
}
