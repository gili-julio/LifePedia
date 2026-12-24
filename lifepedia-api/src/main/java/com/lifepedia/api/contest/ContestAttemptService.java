package com.lifepedia.api.contest;

import com.lifepedia.api.config.TimeProperties;
import com.lifepedia.api.contest.ContestDtos.AttemptDetail;
import com.lifepedia.api.contest.ContestDtos.AttemptRequest;
import com.lifepedia.api.contest.ContestDtos.AttemptSummary;
import com.lifepedia.api.contest.ContestDtos.CustomBlock;
import com.lifepedia.api.contest.ContestDtos.ItemUpdate;
import com.lifepedia.api.contest.ContestDtos.ItemView;
import com.lifepedia.api.contest.ContestQuestion.Difficulty;
import com.lifepedia.api.contest.ContestQuestion.Kind;
import com.lifepedia.api.contest.ContestRules.Block;
import com.lifepedia.api.contest.ContestRules.Graded;
import com.lifepedia.api.contest.ContestRules.Result;
import com.lifepedia.api.contest.ContestRules.Rules;
import com.lifepedia.api.shared.BusinessException;
import com.lifepedia.api.shared.NotFoundException;
import com.lifepedia.api.shared.PageResponse;
import com.lifepedia.api.shared.Paging;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Simulados: sorteio pelo modelo da banca (ou montado), cronômetro, folha de respostas e correção só no fim. */
@Service
public class ContestAttemptService {

    static final int MAX_OPEN = 3;
    /** Folga depois do tempo para a última marcação chegar. */
    static final int GRACE_MINUTES = 2;
    private static final UUID NONE = new UUID(0, 0);
    private static final Map<String, String> SORT = Map.of("startedAt", "a.startedAt");

    private final ContestAttemptRepository attempts;
    private final ContestAttemptItemRepository items;
    private final ContestQuestionRepository questions;
    private final ContestModelRepository models;
    private final ContestEssayRepository essays;
    private final ContestService contests;
    private final ContestEssayService essayService;
    private final ContestProgress progress;
    private final ContestViews views;
    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final Clock clock;
    private final TimeProperties time;

    public ContestAttemptService(ContestAttemptRepository attempts, ContestAttemptItemRepository items,
                                 ContestQuestionRepository questions, ContestModelRepository models, ContestEssayRepository essays,
                                 ContestService contests, ContestEssayService essayService, ContestProgress progress,
                                 ContestViews views, JdbcClient jdbc, JsonMapper json, Clock clock, TimeProperties time) {
        this.attempts = attempts;
        this.items = items;
        this.questions = questions;
        this.models = models;
        this.essays = essays;
        this.contests = contests;
        this.essayService = essayService;
        this.progress = progress;
        this.views = views;
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
        this.time = time;
    }

    @Transactional
    public AttemptDetail create(UUID userId, AttemptRequest request) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (attempts.countByUserIdAndFinishedAtIsNull(userId) >= MAX_OPEN) {
            closeExpired(userId, now);
            if (attempts.countByUserIdAndFinishedAtIsNull(userId) >= MAX_OPEN) {
                throw new BusinessException(HttpStatus.CONFLICT, "Termine um dos simulados abertos antes de começar outro.");
            }
        }
        boolean onlyNew = Boolean.TRUE.equals(request.onlyNew());
        String name;
        int duration;
        boolean penalty;
        List<Block> blocks;
        int essayCount;
        Set<Kind> kinds;
        Rules base;
        UUID modelId = null;
        if (request.modelId() != null) {
            ContestModel model = models.findById(request.modelId()).orElseThrow(() -> new NotFoundException("Modelo não encontrado."));
            modelId = model.getId();
            name = blank(request.name()) ? model.getName() : request.name().trim();
            duration = model.getDurationMinutes();
            penalty = model.isPenalty();
            blocks = contests.blocks(model.getBlocks());
            essayCount = model.getEssays();
            kinds = Set.of(penalty ? Kind.TRUE_FALSE : Kind.MULTIPLE_CHOICE);
            base = new Rules(blocks, essayCount, model.getEssayPoints(), model.getEssayMin(), model.getMinCorrect(), List.of());
        } else {
            if (request.blocks() == null || request.blocks().isEmpty()) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Escolha um modelo ou monte os blocos do simulado.");
            }
            blocks = new ArrayList<>();
            int n = 0;
            for (CustomBlock b : request.blocks()) {
                n++;
                String label = n + ". " + String.join(", ", b.disciplines());
                blocks.add(new Block(label.length() > 80 ? label.substring(0, 77) + "..." : label, b.disciplines(), b.count(), null));
            }
            essayCount = request.essays() == null ? 0 : request.essays();
            int total = blocks.stream().mapToInt(Block::count).sum();
            duration = request.durationMinutes() != null ? request.durationMinutes() : Math.max(10, total * 3 + essayCount * 40);
            penalty = Boolean.TRUE.equals(request.penalty());
            kinds = request.kind() == null || request.kind() == Kind.ESSAY
                    ? Set.of(Kind.MULTIPLE_CHOICE, Kind.TRUE_FALSE) : Set.of(request.kind());
            name = blank(request.name()) ? "Simulado montado" : request.name().trim();
            base = new Rules(blocks, essayCount, BigDecimal.ZERO, null, null, List.of());
        }
        if (blocks.stream().mapToInt(Block::count).sum() > 200) throw new BusinessException(HttpStatus.BAD_REQUEST, "Até 200 questões.");

        Set<UUID> picked = new LinkedHashSet<>();
        List<String> warnings = new ArrayList<>();
        List<UUID> order = new ArrayList<>();
        List<String> blockOf = new ArrayList<>();
        Difficulty difficulty = request.modelId() == null ? request.difficulty() : null;
        for (Block block : blocks) {
            List<UUID> ids = draw(userId, block.disciplines(), kinds, difficulty, block.count(), picked, onlyNew);
            if (ids.size() < block.count()) {
                warnings.add("Faltaram " + (block.count() - ids.size()) + " questões de " + block.label() + " na base.");
            }
            picked.addAll(ids);
            ids.forEach(id -> {
                order.add(id);
                blockOf.add(block.label());
            });
        }
        if (essayCount > 0) {
            Set<String> disciplines = new LinkedHashSet<>();
            blocks.forEach(b -> disciplines.addAll(b.disciplines()));
            List<UUID> ids = draw(userId, List.copyOf(disciplines), Set.of(Kind.ESSAY), null, essayCount, picked, onlyNew);
            if (ids.size() < essayCount) warnings.add("Faltaram " + (essayCount - ids.size()) + " discursivas na base.");
            ids.forEach(id -> {
                order.add(id);
                blockOf.add("Discursivas");
            });
        }
        if (order.isEmpty()) throw new BusinessException(HttpStatus.BAD_REQUEST, "A base ainda não tem questões para esse simulado.");
        Rules rules = new Rules(base.blocks(), base.essays(), base.essayPoints(), base.essayMin(), base.minCorrect(), warnings);
        ContestAttempt attempt = attempts.save(new ContestAttempt(userId, modelId, name.length() > 160 ? name.substring(0, 160) : name,
                duration, penalty, json.writeValueAsString(rules), now));
        for (int i = 0; i < order.size(); i++) items.save(new ContestAttemptItem(attempt.getId(), order.get(i), i + 1, blockOf.get(i)));
        return detail(attempt, now);
    }

    @Transactional
    public PageResponse<AttemptSummary> page(UUID userId, int page, int size) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        closeExpired(userId, now);
        Page<ContestAttempt> result = attempts.page(userId, Paging.pageable(page, size, "startedAt,desc", SORT, "startedAt,desc", "a.id"));
        List<ContestAttempt> list = result.getContent();
        Map<UUID, List<ContestAttemptItem>> byAttempt = items.findByAttemptIdIn(list.stream().map(ContestAttempt::getId).toList()).stream()
                .collect(Collectors.groupingBy(ContestAttemptItem::getAttemptId));
        Map<UUID, ContestQuestion> qs = questionsOf(byAttempt.values().stream().flatMap(List::stream).toList());
        Map<UUID, ContestEssay> es = essaysOf(byAttempt.values().stream().flatMap(List::stream).toList());
        return PageResponse.of(result, rows -> rows.stream().map(a -> {
            List<ContestAttemptItem> own = byAttempt.getOrDefault(a.getId(), List.of());
            int answered = (int) own.stream().filter(i -> i.getAnswer() != null || !blank(i.getEssayText())).count();
            return new AttemptSummary(a.getId(), a.getName(), a.getModelId(), a.getStartedAt(), a.deadline(), a.getFinishedAt(), own.size(),
                    answered, a.getFinishedAt() == null ? null : result(a, own, qs, es));
        }).toList());
    }

    /** Detalhe; simulado com o tempo acabado é corrigido na hora. */
    @Transactional
    public AttemptDetail detail(UUID userId, UUID id) {
        ContestAttempt attempt = own(userId, id);
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (attempt.getFinishedAt() == null && now.isAfter(attempt.deadline().plusMinutes(GRACE_MINUTES)))
                finish(attempt, attempt.deadline());
        return detail(attempt, now);
    }

    @Transactional
    public ItemView update(UUID userId, UUID id, UUID itemId, ItemUpdate update) {
        ContestAttempt attempt = own(userId, id);
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (attempt.getFinishedAt() != null) throw new BusinessException(HttpStatus.CONFLICT, "O simulado já terminou.");
        if (now.isAfter(attempt.deadline().plusMinutes(GRACE_MINUTES))) throw new BusinessException(HttpStatus.CONFLICT, "O tempo acabou.");
        ContestAttemptItem item = items.findByIdAndAttemptId(itemId, id)
                .orElseThrow(() -> new NotFoundException("Questão não encontrada."));
        ContestQuestion q = questions.findById(item.getQuestionId()).orElseThrow(() -> new NotFoundException("Questão não encontrada."));
        if (update.answer() != null) {
            String answer = update.answer().isEmpty() ? null : update.answer();
            if (answer != null) checkAnswer(q, answer);
            item.setAnswer(answer);
        }
        if (update.marked() != null) item.setMarked(update.marked());
        if (update.essayText() != null) {
            if (q.getKind() != Kind.ESSAY) throw new BusinessException(HttpStatus.BAD_REQUEST, "Essa questão não é discursiva.");
            item.setEssayText(update.essayText().isBlank() ? null : update.essayText());
        }
        ContestViews.Context context = views.context(null, List.of(q));
        return new ItemView(item.getId(), item.getPosition(), item.getBlock(), views.view(q, context), item.getAnswer(), item.isMarked(),
                item.getEssayText(), null, null, null);
    }

    @Transactional
    public AttemptDetail finish(UUID userId, UUID id) {
        ContestAttempt attempt = own(userId, id);
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (attempt.getFinishedAt() == null) finish(attempt, now.isAfter(attempt.deadline()) ? attempt.deadline() : now);
        return detail(attempt, now);
    }

    /** Correção da discursiva do simulado terminado (fora de transação: a IA demora). */
    public AttemptDetail correct(UUID userId, UUID id, UUID itemId) {
        ContestAttempt attempt = attempts.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Simulado não encontrado."));
        if (attempt.getFinishedAt() == null) throw new BusinessException(HttpStatus.CONFLICT, "Termine o simulado antes de corrigir.");
        ContestAttemptItem item = items.findByIdAndAttemptId(itemId, id)
                .orElseThrow(() -> new NotFoundException("Questão não encontrada."));
        if (item.getEssayId() != null) throw new BusinessException(HttpStatus.CONFLICT, "Essa discursiva já foi corrigida.");
        ContestQuestion q = questions.findById(item.getQuestionId()).orElseThrow(() -> new NotFoundException("Questão não encontrada."));
        essayService.correct(userId, q, item.getEssayText(), essay -> items.findById(itemId).ifPresent(i -> i.setEssayId(essay.getId())));
        return detail(userId, id);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        attempts.delete(own(userId, id));
    }

    private void finish(ContestAttempt attempt, OffsetDateTime at) {
        List<ContestAttemptItem> list = items.findByAttemptIdOrderByPositionAsc(attempt.getId());
        Map<UUID, ContestQuestion> qs = questionsOf(list);
        LocalDate today = LocalDate.now(clock.withZone(time.zone()));
        for (ContestAttemptItem item : list) {
            ContestQuestion q = qs.get(item.getQuestionId());
            if (q == null || q.getKind() == Kind.ESSAY) continue;
            if (item.getAnswer() == null) {
                item.setCorrect(false);
                continue;
            }
            boolean correct = "X".equals(q.getAnswer()) || item.getAnswer().equals(q.getAnswer());
            item.setCorrect(correct);
            progress.record(attempt.getUserId(), q, attempt.getId(), item.getAnswer(), correct, today);
        }
        attempt.finish(at);
    }

    private void closeExpired(UUID userId, OffsetDateTime now) {
        for (ContestAttempt a : attempts.findByUserIdOrderByStartedAtAsc(userId)) {
            if (a.getFinishedAt() == null && now.isAfter(a.deadline().plusMinutes(GRACE_MINUTES))) finish(a, a.deadline());
        }
    }

    private AttemptDetail detail(ContestAttempt attempt, OffsetDateTime now) {
        List<ContestAttemptItem> list = items.findByAttemptIdOrderByPositionAsc(attempt.getId());
        Map<UUID, ContestQuestion> qs = questionsOf(list);
        Map<UUID, ContestEssay> es = essaysOf(list);
        boolean finished = attempt.getFinishedAt() != null;
        ContestViews.Context context = views.context(finished ? attempt.getUserId() : null, qs.values());
        List<ItemView> out = new ArrayList<>();
        boolean hasEssay = false;
        for (ContestAttemptItem item : list) {
            ContestQuestion q = qs.get(item.getQuestionId());
            if (q == null) continue;
            hasEssay |= q.getKind() == Kind.ESSAY;
            out.add(new ItemView(item.getId(), item.getPosition(), item.getBlock(), views.view(q, context), item.getAnswer(),
                    item.isMarked(), item.getEssayText(), item.getCorrect(), finished ? views.reveal(q, false) : null,
                    item.getEssayId() == null ? null : views.essay(es.get(item.getEssayId()))));
        }
        return new AttemptDetail(attempt.getId(), attempt.getName(), attempt.getModelId(), attempt.getDurationMinutes(),
                attempt.isPenalty(),
                attempt.getStartedAt(), attempt.deadline(), attempt.getFinishedAt(), now, out,
                finished ? result(attempt, list, qs, es) : null, rules(attempt).warnings(),
                finished && hasEssay ? essayService.quota(attempt.getUserId()) : null);
    }

    private Result result(ContestAttempt attempt, List<ContestAttemptItem> list, Map<UUID, ContestQuestion> qs,
            Map<UUID, ContestEssay> es) {
        List<Graded> graded = new ArrayList<>();
        List<BigDecimal> scores = new ArrayList<>();
        int essayCount = 0;
        BigDecimal essayMax = BigDecimal.ZERO;
        for (ContestAttemptItem item : list) {
            ContestQuestion q = qs.get(item.getQuestionId());
            if (q == null) continue;
            if (q.getKind() == Kind.ESSAY) {
                essayCount++;
                essayMax = essayMax.add(q.getMaxPoints() == null ? BigDecimal.ZERO : q.getMaxPoints());
                ContestEssay essay = item.getEssayId() == null ? null : es.get(item.getEssayId());
                if (essay != null) scores.add(essay.getScore());
                else if (blank(item.getEssayText())) scores.add(BigDecimal.ZERO);
            } else {
                graded.add(new Graded(item.getBlock(), q.getKind() == Kind.TRUE_FALSE, item.getAnswer() != null,
                        Boolean.TRUE.equals(item.getCorrect())));
            }
        }
        return ContestRules.result(rules(attempt), attempt.isPenalty(), graded, scores, essayCount, essayMax);
    }

    private Rules rules(ContestAttempt attempt) {
        try {
            Rules rules = json.readValue(attempt.getRules(), Rules.class);
            return new Rules(rules.blocks() == null ? List.of() : rules.blocks(), rules.essays(),
                    rules.essayPoints() == null ? BigDecimal.ZERO : rules.essayPoints(), rules.essayMin(), rules.minCorrect(),
                    rules.warnings() == null ? List.of() : rules.warnings());
        } catch (JacksonException e) {
            return new Rules(List.of(), 0, BigDecimal.ZERO, null, null, List.of());
        }
    }

    /** Sorteia questões publicadas, primeiro as que a pessoa nunca respondeu. */
    private List<UUID> draw(UUID userId, List<String> disciplines, Set<Kind> kinds, Difficulty difficulty, int count, Set<UUID> exclude,
                            boolean onlyNew) {
        if (disciplines.isEmpty() || count <= 0) return List.of();
        boolean essay = kinds.contains(Kind.ESSAY);
        String seen = essay ? "exists (select 1 from contest_essays s where s.user_id = :u and s.question_id = q.id)"
                : "exists (select 1 from contest_answers a where a.user_id = :u and a.question_id = q.id)";
        String sql = "select q.id from contest_questions q where q.status = 'PUBLISHED' and not q.cancelled and not q.outdated "
                + "and q.kind in (:kinds) and q.discipline in (:d) and q.id not in (:exclude)"
                + (difficulty == null ? "" : " and q.difficulty = :difficulty")
                + (onlyNew ? " and not " + seen : "")
                + " order by " + seen + ", random() limit :n";
        JdbcClient.StatementSpec spec = jdbc.sql(sql).param("u", userId).param("kinds", kinds.stream().map(Enum::name).toList())
                .param("d", disciplines).param("exclude", exclude.isEmpty() ? List.of(NONE) : List.copyOf(exclude)).param("n", count);
        if (difficulty != null) spec = spec.param("difficulty", difficulty.name());
        return spec.query(UUID.class).list();
    }

    private void checkAnswer(ContestQuestion q, String answer) {
        boolean ok = switch (q.getKind()) {
            case TRUE_FALSE -> answer.equals("C") || answer.equals("E");
            case MULTIPLE_CHOICE -> views.options(q.getOptions()).stream().anyMatch(o -> o.letter().equals(answer));
            case ESSAY -> false;
        };
        if (!ok) throw new BusinessException(HttpStatus.BAD_REQUEST, "Resposta inválida para essa questão.");
    }

    private Map<UUID, ContestQuestion> questionsOf(Collection<ContestAttemptItem> list) {
        return questions.findAllById(list.stream().map(ContestAttemptItem::getQuestionId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(ContestQuestion::getId, Function.identity()));
    }

    private Map<UUID, ContestEssay> essaysOf(Collection<ContestAttemptItem> list) {
        Set<UUID> ids = list.stream().map(ContestAttemptItem::getEssayId).filter(i -> i != null).collect(Collectors.toSet());
        Map<UUID, ContestEssay> map = new HashMap<>();
        essays.findAllById(ids).forEach(e -> map.put(e.getId(), e));
        return map;
    }

    private ContestAttempt own(UUID userId, UUID id) {
        return attempts.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("Simulado não encontrado."));
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
