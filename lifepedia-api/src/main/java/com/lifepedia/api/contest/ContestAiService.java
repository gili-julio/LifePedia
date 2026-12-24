package com.lifepedia.api.contest;

import com.lifepedia.api.config.AiProperties;
import com.lifepedia.api.contest.ContestDtos.Criterion;
import com.lifepedia.api.contest.ContestDtos.CriterionScore;
import com.lifepedia.api.contest.ContestDtos.EssayFeedback;
import com.lifepedia.api.contest.ContestDtos.GenerateRequest;
import com.lifepedia.api.contest.ContestDtos.OptionItem;
import com.lifepedia.api.contest.ContestImporter.Parsed;
import com.lifepedia.api.contest.ContestQuestion.Difficulty;
import com.lifepedia.api.contest.ContestQuestion.Origin;
import com.lifepedia.api.shared.BusinessException;
import com.lifepedia.api.shared.RateLimiter;
import com.lifepedia.api.shared.ai.AiUsage.Outcome;
import com.lifepedia.api.shared.ai.AiUsageLog;
import com.lifepedia.api.shared.ai.GeminiClient;
import com.lifepedia.api.shared.ai.GeminiClient.AiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** IA do Concursos (Gemini): gerar questões, classificar a dificuldade e corrigir discursivas. Nada disso roda em transação. */
@Service
public class ContestAiService {

    private static final Duration DAY = Duration.ofDays(1);
    private static final String GLOBAL_KEY = "contest-ai:all";
    private static final BigDecimal QUARTER = new BigDecimal("0.25");

    private final GeminiClient gemini;
    private final AiProperties properties;
    private final AiUsageLog usage;
    private final RateLimiter rateLimiter;
    private final ContestImporter importer;
    private final ContestViews views;
    private final JsonMapper json;

    public ContestAiService(GeminiClient gemini, AiProperties properties, AiUsageLog usage, RateLimiter rateLimiter,
                            ContestImporter importer, ContestViews views, JsonMapper json) {
        this.gemini = gemini;
        this.properties = properties;
        this.usage = usage;
        this.rateLimiter = rateLimiter;
        this.importer = importer;
        this.views = views;
        this.json = json;
    }

    public record Correction(BigDecimal score, EssayFeedback feedback) {
    }

    boolean enabled() {
        return gemini.enabled();
    }

    /** Questões novas no estilo da banca; voltam como rascunho para um admin revisar. */
    List<Parsed> generate(UUID userId, GenerateRequest request, List<String> warnings) {
        String answer = call(userId, AiUsageLog.CONTEST_GENERATE, ContestPrompts.generate(request.kind(), request.discipline(),
                request.subject(), request.difficulty(), request.board(), request.count()));
        try {
            JsonNode node = json.readTree(answer);
            ObjectNode root = json.createObjectNode();
            root.put("fonte", "Gerada pelo LifePedia (IA, estilo " + request.board() + ")");
            root.put("origem", "GERADA");
            root.put("estilo", request.board());
            root.set("questoes", node.path("questoes").isArray() ? node.path("questoes") : json.createArrayNode());
            List<Parsed> parsed = new ArrayList<>();
            for (Parsed p : importer.parse(root, Origin.GENERATED, warnings)) {
                if (p.kind() != request.kind() || parsed.size() >= request.count()) continue;
                parsed.add(new Parsed(null, null, p.kind(), request.discipline(), p.subjects(), p.supportText(), p.statement(),
                        p.options(), p.answer(), p.explanation(), p.expectedAnswer(), p.criteria(), p.maxPoints(), p.maxLines(),
                        request.difficulty(), false, false, p.sourceNote(), Origin.GENERATED, request.board()));
            }
            usage.record(userId, AiUsageLog.CONTEST_GENERATE, Outcome.SUCCESS, 0, parsed.size(), 0);
            if (parsed.isEmpty()) throw new BusinessException(HttpStatus.BAD_GATEWAY, "A IA não devolveu questões válidas. Tente de novo.");
            return parsed;
        } catch (JacksonException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "A IA não devolveu questões válidas. Tente de novo.");
        }
    }

    /** Dificuldade de cada questão (pela posição na lista); as que a IA pular ficam de fora. */
    Map<Integer, Difficulty> classify(UUID userId, List<ContestQuestion> questions) {
        ArrayNode items = json.createArrayNode();
        for (int i = 0; i < questions.size(); i++) {
            ContestQuestion q = questions.get(i);
            ObjectNode item = items.addObject().put("i", i).put("disciplina", q.getDiscipline()).put("enunciado", q.getStatement());
            if (q.getSupportText() != null) item.put("texto", q.getSupportText());
            ArrayNode options = item.putArray("alternativas");
            for (OptionItem o : views.options(q.getOptions())) options.add(o.letter() + ") " + o.text());
            item.put("gabarito", q.getAnswer());
        }
        String answer = call(userId, AiUsageLog.CONTEST_CLASSIFY, ContestPrompts.classify(json.writeValueAsString(items)));
        Map<Integer, Difficulty> result = new HashMap<>();
        try {
            for (JsonNode item : json.readTree(answer).path("itens")) {
                int i = item.path("i").asInt(-1);
                Difficulty d = ContestImporter.difficulty(item.path("dificuldade").asString(null));
                if (i >= 0 && i < questions.size() && d != null) result.put(i, d);
            }
        } catch (JacksonException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "A IA não conseguiu classificar agora. Tente de novo.");
        }
        return result;
    }

    /** Corrige a discursiva pelos critérios da questão; nota de cada critério presa ao máximo dele, em passos de 0,25. */
    Correction correct(UUID userId, ContestQuestion q, String text) {
        List<Criterion> criteria = views.criteria(q.getCriteria());
        StringBuilder lines = new StringBuilder();
        for (Criterion c : criteria) lines.append("- ").append(c.name()).append(": ").append(c.points().toPlainString()).append('\n');
        String answer = call(userId, AiUsageLog.CONTEST_ESSAY, ContestPrompts.correct(q.getStatement(), q.getSupportText(),
                q.getExpectedAnswer(), lines.toString(), q.getMaxPoints().toPlainString(), q.getMaxLines(), text));
        try {
            JsonNode root = json.readTree(answer);
            Map<String, JsonNode> byName = new HashMap<>();
            List<JsonNode> given = new ArrayList<>();
            for (JsonNode c : root.path("criterios")) {
                given.add(c);
                byName.put(c.path("nome").asString("").trim().toLowerCase(Locale.ROOT), c);
            }
            List<CriterionScore> scores = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;
            for (int i = 0; i < criteria.size(); i++) {
                Criterion c = criteria.get(i);
                JsonNode node = byName.getOrDefault(c.name().trim().toLowerCase(Locale.ROOT), i < given.size() ? given.get(i) : null);
                BigDecimal score = node == null ? BigDecimal.ZERO : clamp(node.path("nota"), c.points());
                total = total.add(score);
                scores.add(new CriterionScore(c.name(), score, c.points(),
                        node == null ? null : clip(node.path("comentario").asString(null), 1000)));
            }
            EssayFeedback feedback = new EssayFeedback(scores, list(root.path("pontosFortes")), list(root.path("faltou")),
                    clip(root.path("resumo").asString(null), 1500));
            return new Correction(total.min(q.getMaxPoints()).setScale(2, RoundingMode.HALF_UP), feedback);
        } catch (JacksonException e) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "A IA não conseguiu corrigir agora. Tente de novo.");
        }
    }

    String feedbackJson(Correction correction) {
        return json.writeValueAsString(correction.feedback());
    }

    private String call(UUID userId, String feature, String prompt) {
        if (!gemini.enabled()) throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "A IA não está ligada neste servidor.");
        if (!rateLimiter.tryAcquire(GLOBAL_KEY, properties.dailyLimit(), DAY)) {
            throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS, "A IA chegou ao limite do dia. Tente amanhã.");
        }
        long started = System.nanoTime();
        try {
            String answer = gemini.generateJson(prompt, List.of());
            if (!feature.equals(AiUsageLog.CONTEST_GENERATE)) usage.record(userId, feature, Outcome.SUCCESS, 0, 1, ms(started));
            return answer;
        } catch (AiException e) {
            usage.record(userId, feature, Outcome.valueOf(e.failure().name()), 0, 0, ms(started));
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "A IA não respondeu agora. Tente de novo em instantes.");
        }
    }

    private static BigDecimal clamp(JsonNode node, BigDecimal max) {
        if (!node.isNumber()) return BigDecimal.ZERO;
        BigDecimal value = node.decimalValue().max(BigDecimal.ZERO).min(max);
        return value.divide(QUARTER, 0, RoundingMode.HALF_UP).multiply(QUARTER).min(max).setScale(2, RoundingMode.HALF_UP);
    }

    private static List<String> list(JsonNode node) {
        List<String> list = new ArrayList<>();
        for (JsonNode item : node) {
            String text = clip(item.asString(null), 300);
            if (text != null && !text.isBlank() && list.size() < 10) list.add(text);
        }
        return list;
    }

    private static String clip(String text, int max) {
        if (text == null) return null;
        String trimmed = text.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }

    private static long ms(long started) {
        return (System.nanoTime() - started) / 1_000_000;
    }
}
