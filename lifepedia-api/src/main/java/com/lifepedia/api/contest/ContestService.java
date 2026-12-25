package com.lifepedia.api.contest;

import com.lifepedia.api.config.TimeProperties;
import com.lifepedia.api.contest.ContestDtos.AnswerExport;
import com.lifepedia.api.contest.ContestDtos.AnswerRequest;
import com.lifepedia.api.contest.ContestDtos.AnswerResult;
import com.lifepedia.api.contest.ContestDtos.AttemptExport;
import com.lifepedia.api.contest.ContestDtos.BlockView;
import com.lifepedia.api.contest.ContestDtos.ContestExport;
import com.lifepedia.api.contest.ContestDtos.DisciplineStat;
import com.lifepedia.api.contest.ContestDtos.EssayExport;
import com.lifepedia.api.contest.ContestDtos.EssayRequest;
import com.lifepedia.api.contest.ContestDtos.EssayResult;
import com.lifepedia.api.contest.ContestDtos.ExamRef;
import com.lifepedia.api.contest.ContestDtos.Facet;
import com.lifepedia.api.contest.ContestDtos.Mine;
import com.lifepedia.api.contest.ContestDtos.ModelView;
import com.lifepedia.api.contest.ContestDtos.Options;
import com.lifepedia.api.contest.ContestDtos.PlanDiscipline;
import com.lifepedia.api.contest.ContestDtos.PlanExport;
import com.lifepedia.api.contest.ContestDtos.PlanRequest;
import com.lifepedia.api.contest.ContestDtos.PlanView;
import com.lifepedia.api.contest.ContestDtos.QuestionDetail;
import com.lifepedia.api.contest.ContestDtos.QuestionView;
import com.lifepedia.api.contest.ContestDtos.ReviewItem;
import com.lifepedia.api.contest.ContestDtos.Reviews;
import com.lifepedia.api.contest.ContestDtos.Stats;
import com.lifepedia.api.contest.ContestDtos.SubjectStat;
import com.lifepedia.api.contest.ContestDtos.Summary;
import com.lifepedia.api.contest.ContestDtos.TasksCreated;
import com.lifepedia.api.contest.ContestDtos.WeekGoal;
import com.lifepedia.api.contest.ContestDtos.WeekStat;
import com.lifepedia.api.contest.ContestQuestion.Difficulty;
import com.lifepedia.api.contest.ContestQuestion.Kind;
import com.lifepedia.api.contest.ContestQuestion.Origin;
import com.lifepedia.api.contest.ContestQuestion.Status;
import com.lifepedia.api.contest.ContestRules.Block;
import com.lifepedia.api.search.SearchText;
import com.lifepedia.api.shared.BusinessException;
import com.lifepedia.api.shared.NotFoundException;
import com.lifepedia.api.shared.PageResponse;
import com.lifepedia.api.shared.Paging;
import com.lifepedia.api.task.TaskLinks;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Concursos para quem estuda: questões com filtros, treino, discursiva corrigida, revisão, desempenho e plano até a prova. */
@Service
public class ContestService {

    static final int DEFAULT_GOAL = 20;
    static final String TAG = "Concursos";
    private static final String TAG_COLOR = "#ec4899";
    private static final int REVIEW_PAGE = 50;
    private static final TypeReference<List<Block>> BLOCKS = new TypeReference<>() {
    };
    private static final TypeReference<List<PlanDiscipline>> PLAN_DISCIPLINES = new TypeReference<>() {
    };
    /** Ordenação da lista (nome público → expressão SQL; lista fechada). */
    private static final Map<String, String> SORTS = Map.of(
            "recent", "q.created_at desc, q.id",
            "exam", "e.year desc nulls last, e.name nulls last, q.number nulls last, q.id",
            "difficulty", "case q.difficulty when 'EASY' then 0 when 'MEDIUM' then 1 else 2 end, q.id",
            "random", "md5(q.id::text || :seed), q.id");

    private final ContestQuestionRepository questions;
    private final ContestModelRepository models;
    private final ContestReviewRepository reviews;
    private final ContestPlanRepository plans;
    private final ContestAttemptRepository attempts;
    private final ContestAttemptItemRepository items;
    private final ContestAnswerRepository answers;
    private final ContestEssayRepository essays;
    private final ContestViews views;
    private final ContestProgress progress;
    private final ContestEssayService essayService;
    private final TaskLinks tasks;
    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final Clock clock;
    private final TimeProperties time;

    public ContestService(ContestQuestionRepository questions, ContestModelRepository models, ContestReviewRepository reviews,
                          ContestPlanRepository plans, ContestAttemptRepository attempts, ContestAttemptItemRepository items,
                          ContestAnswerRepository answers, ContestEssayRepository essays, ContestViews views,
                          ContestProgress progress, ContestEssayService essayService, TaskLinks tasks, JdbcClient jdbc,
                          JsonMapper json, Clock clock, TimeProperties time) {
        this.questions = questions;
        this.models = models;
        this.reviews = reviews;
        this.plans = plans;
        this.attempts = attempts;
        this.items = items;
        this.answers = answers;
        this.essays = essays;
        this.views = views;
        this.progress = progress;
        this.essayService = essayService;
        this.tasks = tasks;
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
        this.time = time;
    }

    /** Filtros da lista; {@code status} só vale para o admin (pessoas veem só as publicadas). */
    public record Filter(String discipline, String subject, Difficulty difficulty, Kind kind, Origin origin, String board,
                         Integer year, UUID examId, String q, Mine mine, boolean includeCancelled, Status status) {
    }

    @Transactional(readOnly = true)
    public Options options() {
        String where = "from contest_questions q where q.status = 'PUBLISHED'";
        List<Facet> disciplines = jdbc.sql("select q.discipline, count(*) " + where + " group by q.discipline order by q.discipline")
                .query((rs, n) -> new Facet(rs.getString(1), rs.getLong(2))).list();
        Map<String, List<Facet>> subjects = new LinkedHashMap<>();
        jdbc.sql("select q.discipline, s.subject, count(*) " + where.replace("from contest_questions q",
                        "from contest_questions q cross join lateral jsonb_array_elements_text(q.subjects::jsonb) s(subject)")
                        + " group by 1, 2 order by 1, 2")
                .query((rs, n) -> {
                    subjects.computeIfAbsent(rs.getString(1), k -> new ArrayList<>()).add(new Facet(rs.getString(2), rs.getLong(3)));
                    return null;
                }).list();
        List<Facet> boards = jdbc.sql("select e.board, count(*) from contest_questions q join contest_exams e on e.id = q.exam_id "
                        + "where q.status = 'PUBLISHED' group by e.board order by e.board")
                .query((rs, n) -> new Facet(rs.getString(1), rs.getLong(2))).list();
        List<Integer> years = jdbc.sql("select distinct e.year from contest_exams e order by e.year desc").query(Integer.class).list();
        List<ExamRef> exams = examRefs();
        long total = questions.countByStatus(Status.PUBLISHED);
        return new Options(disciplines, subjects, boards, years, exams, total, questions.countEssays());
    }

    @Transactional(readOnly = true)
    public PageResponse<QuestionView> page(UUID userId, Filter filter, int page, int size, String sort) {
        return PageResponse.of(search(userId, filter, page, size, sort), list -> {
            ContestViews.Context context = views.context(userId, list);
            return list.stream().map(q -> views.view(q, context)).toList();
        });
    }

    /** Página de questões pelos filtros (SQL montado só com trechos fixos; valores sempre como parâmetro). */
    Page<ContestQuestion> search(UUID userId, Filter f, int page, int size, String sort) {
        if (page < 0) throw new BusinessException(HttpStatus.BAD_REQUEST, "Página inválida.");
        if (size < 1 || size > Paging.MAX_SIZE) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Itens por página: de 1 a " + Paging.MAX_SIZE + ".");
        }
        String order = SORTS.get(sort == null || sort.isBlank() ? "exam" : sort);
        if (order == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "Ordenação inválida.");
        Map<String, Object> params = new HashMap<>();
        StringBuilder where = new StringBuilder(" from contest_questions q left join contest_exams e on e.id = q.exam_id where 1 = 1");
        if (f.status() == null) {
            where.append(" and q.status = 'PUBLISHED'");
        } else {
            where.append(" and q.status = :status");
            params.put("status", f.status().name());
        }
        if (!f.includeCancelled()) where.append(" and not q.cancelled and not q.outdated");
        add(where, params, f.discipline(), " and q.discipline = :discipline", "discipline");
        add(where, params, f.subject(), " and jsonb_exists(q.subjects::jsonb, :subject)", "subject");
        add(where, params, f.difficulty() == null ? null : f.difficulty().name(), " and q.difficulty = :difficulty", "difficulty");
        add(where, params, f.kind() == null ? null : f.kind().name(), " and q.kind = :kind", "kind");
        add(where, params, f.origin() == null ? null : f.origin().name(), " and q.origin = :origin", "origin");
        add(where, params, f.board(), " and e.board = :board", "board");
        add(where, params, f.year(), " and e.year = :year", "year");
        add(where, params, f.examId(), " and q.exam_id = :examId", "examId");
        add(where, params, SearchText.listPattern(f.q()),
                " and search_norm(coalesce(q.support_text, '') || ' ' || q.statement || ' ' || q.options) like :text escape '\\'", "text");
        Mine mine = f.mine() == null ? Mine.ALL : f.mine();
        if (mine != Mine.ALL && userId != null) {
            String last = "(select a.correct from contest_answers a where a.user_id = :userId and a.question_id = q.id "
                    + "order by a.created_at desc limit 1)";
            where.append(switch (mine) {
                case NEW -> " and not exists (select 1 from contest_answers a where a.user_id = :userId and a.question_id = q.id)"
                        + " and not exists (select 1 from contest_essays s where s.user_id = :userId and s.question_id = q.id)";
                case WRONG -> " and " + last + " = false";
                case RIGHT -> " and " + last + " = true";
                default -> "";
            });
            params.put("userId", userId);
        }
        long total = jdbc.sql("select count(*)" + where).params(params).query(Long.class).single();
        if (order.contains(":seed")) params.put("seed", (userId == null ? "" : userId.toString()) + LocalDate.now(clock));
        List<UUID> ids = jdbc.sql("select q.id" + where + " order by " + order + " limit :limit offset :offset").params(params)
                .param("limit", size).param("offset", (long) page * size).query(UUID.class).list();
        Map<UUID, ContestQuestion> byId = questions.findAllById(ids).stream().collect(Collectors.toMap(ContestQuestion::getId, q -> q));
        List<ContestQuestion> ordered = ids.stream().map(byId::get).filter(q -> q != null).toList();
        return new PageImpl<>(ordered, PageRequest.of(page, size), total);
    }

    @Transactional(readOnly = true)
    public QuestionDetail detail(UUID userId, UUID id, boolean reveal) {
        ContestQuestion q = published(id);
        ContestViews.Context context = views.context(userId, List.of(q));
        QuestionView view = views.view(q, context);
        boolean done = view.mine() != null && (view.mine().answered() > 0 || view.mine().essayDone());
        boolean locked = view.mine() != null && view.mine().lockedAttemptId() != null;
        return new QuestionDetail(view, !locked && (reveal || done) ? views.reveal(q, q.getKind() != Kind.ESSAY) : null,
                essays.findByUserIdAndQuestionIdOrderByCreatedAtDesc(userId, id).stream().map(views::essay).toList(),
                q.getKind() == Kind.ESSAY ? essayService.quota(userId) : null, locked);
    }

    @Transactional
    public AnswerResult answer(UUID userId, UUID id, AnswerRequest request) {
        ContestQuestion q = published(id);
        if (q.getKind() == Kind.ESSAY) throw new BusinessException(HttpStatus.BAD_REQUEST, "Discursiva é corrigida pela IA.");
        requireNotInRunningAttempt(userId, id);
        String answer = request.answer();
        if (q.getKind() == Kind.TRUE_FALSE && !answer.equals("C") && !answer.equals("E")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Responda C (certo) ou E (errado).");
        }
        if (q.getKind() == Kind.MULTIPLE_CHOICE && views.options(q.getOptions()).stream().noneMatch(o -> o.letter().equals(answer))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Alternativa inexistente nessa questão.");
        }
        boolean correct = "X".equals(q.getAnswer()) || answer.equals(q.getAnswer());
        LocalDate due = progress.record(userId, q, null, answer, correct, today());
        questions.save(q);
        return new AnswerResult(correct, views.reveal(q, true), due);
    }

    /** Correção pela IA fora de transação (a chamada demora); grava numa transação curta. */
    public EssayResult essay(UUID userId, UUID id, EssayRequest request) {
        ContestQuestion q = questions.findByIdAndStatus(id, Status.PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Questão não encontrada."));
        requireNotInRunningAttempt(userId, id);
        ContestEssay essay = essayService.correct(userId, q, request.text(), null);
        return new EssayResult(views.essay(essay), views.reveal(q, false), essayService.quota(userId));
    }

    @Transactional(readOnly = true)
    public List<ModelView> models() {
        return models.findAllByOrderByPositionAscNameAsc().stream().map(this::modelView).toList();
    }

    @Transactional(readOnly = true)
    public Reviews reviews(UUID userId) {
        LocalDate today = today();
        List<ContestReview> due = reviews.due(userId, today, PageRequest.of(0, REVIEW_PAGE));
        Map<UUID, ContestQuestion> byId = questions.findAllById(due.stream().map(ContestReview::getQuestionId).toList()).stream()
                .filter(q -> q.getStatus() == Status.PUBLISHED).collect(Collectors.toMap(ContestQuestion::getId, Function.identity()));
        ContestViews.Context context = views.context(userId, byId.values());
        List<ReviewItem> list = due.stream().filter(r -> byId.containsKey(r.getQuestionId()))
                .map(r -> new ReviewItem(views.view(byId.get(r.getQuestionId()), context), r.getStage(), r.getDueOn())).toList();
        return new Reviews(reviews.countByUserIdAndDueOnLessThanEqual(userId, today),
                reviews.countByUserIdAndDueOnGreaterThan(userId, today),
                list);
    }

    @Transactional(readOnly = true)
    public Stats stats(UUID userId, int days) {
        if (days < 1 || days > 365) throw new BusinessException(HttpStatus.BAD_REQUEST, "Período de 1 a 365 dias.");
        LocalDate today = today();
        OffsetDateTime since = start(today.minusDays(days - 1L));
        String zone = time.zone().getId();
        long[] totals = jdbc.sql("select count(*), count(*) filter (where correct) from contest_answers"
                        + " where user_id = :u and created_at >= :s")
                .param("u", userId).param("s", since).query((rs, n) -> new long[] {rs.getLong(1), rs.getLong(2)}).single();
        long todayCount = jdbc.sql("select count(*) from contest_answers where user_id = :u and created_at >= :s")
                .param("u", userId).param("s", start(today)).query(Long.class).single();
        List<DisciplineStat> disciplines = jdbc.sql("""
                        select q.discipline, count(*), count(*) filter (where a.correct) from contest_answers a
                        join contest_questions q on q.id = a.question_id where a.user_id = :u and a.created_at >= :s
                        group by q.discipline order by count(*) desc, q.discipline""")
                .param("u", userId).param("s", since)
                .query((rs, n) -> new DisciplineStat(rs.getString(1), rs.getLong(2), rs.getLong(3),
                        rate(rs.getLong(3), rs.getLong(2)))).list();
        List<SubjectStat> weak = jdbc.sql("""
                        select q.discipline, s.subject, count(*), count(*) filter (where a.correct) from contest_answers a
                        join contest_questions q on q.id = a.question_id
                        cross join lateral jsonb_array_elements_text(q.subjects::jsonb) s(subject)
                        where a.user_id = :u and a.created_at >= :s group by 1, 2 having count(*) >= 3
                        order by count(*) filter (where a.correct)::float / count(*), count(*) desc, 1, 2 limit 8""")
                .param("u", userId).param("s", since)
                .query((rs, n) -> new SubjectStat(rs.getString(1), rs.getString(2), rs.getLong(3), rs.getLong(4),
                        rate(rs.getLong(4), rs.getLong(3)))).list();
        LocalDate firstWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(11);
        Map<LocalDate, long[]> byWeek = new HashMap<>();
        jdbc.sql("""
                        select date_trunc('week', a.created_at at time zone :zone)::date, count(*), count(*) filter (where a.correct)
                        from contest_answers a where a.user_id = :u and a.created_at >= :s group by 1""")
                .param("zone", zone).param("u", userId).param("s", start(firstWeek))
                .query((rs, n) -> byWeek.put(rs.getObject(1, LocalDate.class), new long[] {rs.getLong(2), rs.getLong(3)})).list();
        List<WeekStat> weeks = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            LocalDate week = firstWeek.plusWeeks(i);
            long[] c = byWeek.getOrDefault(week, new long[2]);
            weeks.add(new WeekStat(week, c[0], c[1]));
        }
        Object[] essayTotals = essays.totals(userId, since).getFirst();
        long essayCount = (Long) essayTotals[0];
        Integer essayRate = essayCount == 0 ? null
                : (int) Math.round(100 * ((Number) essayTotals[1]).doubleValue() / ((Number) essayTotals[2]).doubleValue());
        return new Stats(days, totals[0], totals[1], totals[0] == 0 ? null : rate(totals[1], totals[0]), todayCount,
                plans.findByUserId(userId).map(ContestPlan::getDailyGoal).orElse(DEFAULT_GOAL), streak(userId, today), disciplines, weak,
                weeks, reviews.countByUserIdAndDueOnLessThanEqual(userId, today), essayCount, essayRate);
    }

    @Transactional(readOnly = true)
    public PlanView plan(UUID userId) {
        return plans.findByUserId(userId).map(p -> planView(userId, p)).orElse(null);
    }

    @Transactional
    public PlanView savePlan(UUID userId, PlanRequest request) {
        if (request.modelId() != null && !models.existsById(request.modelId())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Modelo de prova não encontrado.");
        }
        Map<String, PlanDiscipline> unique = new LinkedHashMap<>();
        for (PlanDiscipline d : request.disciplines()) unique.putIfAbsent(d.name().trim(), new PlanDiscipline(d.name().trim(), d.weight()));
        ContestPlan plan = plans.findByUserId(userId).orElseGet(() -> new ContestPlan(userId));
        plan.update(request.name().trim(), request.modelId(), request.examDate(), request.dailyGoal(),
                views.write(List.copyOf(unique.values())));
        return planView(userId, plans.save(plan));
    }

    @Transactional
    public void deletePlan(UUID userId) {
        plans.findByUserId(userId).ifPresent(plans::delete);
    }

    /** Metas da semana viram tarefas pessoais (uma por disciplina, para domingo), uma vez por semana. */
    @Transactional
    public TasksCreated planTasks(UUID userId) {
        ContestPlan plan = plans.findByUserId(userId).orElseThrow(() -> new NotFoundException("Crie o plano antes."));
        LocalDate monday = today().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (monday.equals(plan.getTasksWeek())) {
            throw new BusinessException(HttpStatus.CONFLICT, "As metas desta semana já viraram tarefas.");
        }
        int created = 0;
        for (Map.Entry<String, Integer> goal : ContestRules.weekTargets(plan.getDailyGoal(), weights(plan)).entrySet()) {
            String title = "Concursos: " + goal.getValue() + " questões de " + goal.getKey();
            if (tasks.createPersonal(userId, title, "Meta da semana do plano " + plan.getName() + ".", monday.plusDays(6), TAG, TAG_COLOR)
                    .isPresent()) {
                created++;
            }
        }
        plan.setTasksWeek(monday);
        return new TasksCreated(created);
    }

    @Transactional(readOnly = true)
    public Summary summary(UUID userId) {
        LocalDate today = today();
        long todayCount = jdbc.sql("select count(*) from contest_answers where user_id = :u and created_at >= :s")
                .param("u", userId).param("s", start(today)).query(Long.class).single();
        PlanView plan = plan(userId);
        UUID open = attempts.findFirstByUserIdAndFinishedAtIsNullOrderByStartedAtDesc(userId)
                .filter(a -> a.deadline().isAfter(OffsetDateTime.now(clock))).map(ContestAttempt::getId).orElse(null);
        return new Summary(todayCount, plan == null ? DEFAULT_GOAL : plan.dailyGoal(),
                reviews.countByUserIdAndDueOnLessThanEqual(userId, today),
                plan, open);
    }

    /** Para o arquivo da conta (só registro). */
    @Transactional(readOnly = true)
    public ContestExport exportData(UUID userId) {
        PlanExport plan = plans.findByUserId(userId)
                .map(p -> new PlanExport(p.getName(), p.getExamDate(), p.getDailyGoal(), planDisciplines(p))).orElse(null);
        List<ContestAttempt> own = attempts.findByUserIdOrderByStartedAtAsc(userId);
        Map<UUID, List<ContestAttemptItem>> byAttempt = items.findByAttemptIdIn(own.stream().map(ContestAttempt::getId).toList()).stream()
                .collect(Collectors.groupingBy(ContestAttemptItem::getAttemptId));
        List<AttemptExport> attemptList = own.stream().map(a -> {
            List<ContestAttemptItem> list = byAttempt.getOrDefault(a.getId(), List.of());
            int correct = (int) list.stream().filter(i -> Boolean.TRUE.equals(i.getCorrect())).count();
            return new AttemptExport(a.getName(), a.getStartedAt(), a.getFinishedAt(), list.size(), correct);
        }).toList();
        List<ContestAnswer> answerList = answers.findByUserIdOrderByCreatedAtAsc(userId);
        Map<UUID, String> disciplines = questions.findAllById(answerList.stream().map(ContestAnswer::getQuestionId)
                .collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(ContestQuestion::getId, ContestQuestion::getDiscipline));
        return new ContestExport(plan,
                attemptList,
                answerList.stream().map(a -> new AnswerExport(a.getQuestionId(), disciplines.get(a.getQuestionId()), a.getAnswer(),
                        a.isCorrect(), a.getCreatedAt())).toList(),
                essays.findByUserIdOrderByCreatedAtAsc(userId).stream()
                        .map(e -> new EssayExport(e.getQuestionId(), e.getScore(), e.getMaxPoints(), e.getCreatedAt())).toList());
    }

    ModelView modelView(ContestModel m) {
        List<Block> blocks = blocks(m.getBlocks());
        Kind kind = m.isPenalty() ? Kind.TRUE_FALSE : Kind.MULTIPLE_CHOICE;
        Set<String> all = new LinkedHashSet<>();
        List<BlockView> views = blocks.stream().map(b -> {
            all.addAll(b.disciplines());
            return new BlockView(b.label(), b.disciplines(), b.count(), b.minCorrect(), available(b.disciplines(), kind));
        }).toList();
        return new ModelView(m.getId(), m.getName(), m.getBoard(), m.getDescription(), m.getDurationMinutes(), m.isPenalty(), views,
                m.getEssays(), m.getEssayPoints(), m.getEssayMin(), m.getMinCorrect(),
                m.getEssays() == 0 ? 0 : available(List.copyOf(all), Kind.ESSAY));
    }

    List<Block> blocks(String value) {
        try {
            return json.readValue(value, BLOCKS);
        } catch (JacksonException e) {
            return List.of();
        }
    }

    private long available(List<String> disciplines, Kind kind) {
        if (disciplines.isEmpty()) return 0;
        return jdbc.sql("select count(*) from contest_questions where status = 'PUBLISHED' and not cancelled and not outdated "
                        + "and kind = :kind and discipline in (:d)")
                .param("kind", kind.name()).param("d", disciplines).query(Long.class).single();
    }

    private PlanView planView(UUID userId, ContestPlan plan) {
        LocalDate today = today();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Map<String, Long> done = new HashMap<>();
        jdbc.sql("""
                        select q.discipline, count(*) from contest_answers a join contest_questions q on q.id = a.question_id
                        where a.user_id = :u and a.created_at >= :s group by q.discipline""")
                .param("u", userId).param("s", start(monday))
                .query((rs, n) -> done.put(rs.getString(1), rs.getLong(2))).list();
        List<WeekGoal> week = ContestRules.weekTargets(plan.getDailyGoal(), weights(plan)).entrySet().stream()
                .map(e -> new WeekGoal(e.getKey(), e.getValue(), done.getOrDefault(e.getKey(), 0L))).toList();
        Integer daysLeft = plan.getExamDate() == null ? null : (int) ChronoUnit.DAYS.between(today, plan.getExamDate());
        return new PlanView(plan.getId(), plan.getName(), plan.getModelId(), plan.getExamDate(), daysLeft, plan.getDailyGoal(),
                planDisciplines(plan), monday, week, monday.equals(plan.getTasksWeek()));
    }

    private Map<String, Integer> weights(ContestPlan plan) {
        Map<String, Integer> weights = new LinkedHashMap<>();
        for (PlanDiscipline d : planDisciplines(plan)) weights.put(d.name(), d.weight());
        return weights;
    }

    private List<PlanDiscipline> planDisciplines(ContestPlan plan) {
        try {
            return json.readValue(plan.getDisciplines(), PLAN_DISCIPLINES);
        } catch (JacksonException e) {
            return List.of();
        }
    }

    private List<ExamRef> examRefs() {
        return jdbc.sql("""
                        select id, board, board_name, agency, agency_name, role, year, name, exam_url, answers_url
                        from contest_exams order by year desc, agency, role""")
                .query((rs, n) -> new ExamRef(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), rs.getInt(7), rs.getString(8), rs.getString(9), rs.getString(10))).list();
    }

    /** Dias seguidos com questão resolvida, contando até hoje (ou até ontem, se hoje ainda não teve). */
    private int streak(UUID userId, LocalDate today) {
        List<LocalDate> days = jdbc.sql("""
                        select distinct (created_at at time zone :zone)::date from contest_answers
                        where user_id = :u and created_at >= :s order by 1 desc""")
                .param("zone", time.zone().getId()).param("u", userId).param("s", start(today.minusDays(400)))
                .query((rs, n) -> rs.getObject(1, LocalDate.class)).list();
        LocalDate expected = !days.isEmpty() && days.getFirst().equals(today) ? today : today.minusDays(1);
        int streak = 0;
        for (LocalDate day : days) {
            if (day.isAfter(expected)) continue;
            if (!day.equals(expected)) break;
            streak++;
            expected = expected.minusDays(1);
        }
        return streak;
    }

    private ContestQuestion published(UUID id) {
        return questions.findByIdAndStatus(id, Status.PUBLISHED).orElseThrow(() -> new NotFoundException("Questão não encontrada."));
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(time.zone()));
    }

    private OffsetDateTime start(LocalDate day) {
        return day.atStartOfDay(time.zone()).toOffsetDateTime();
    }

    private static int rate(long correct, long total) {
        return total == 0 ? 0 : (int) Math.round(100.0 * correct / total);
    }

    private static void add(StringBuilder where, Map<String, Object> params, Object value, String clause, String name) {
        if (value == null || value instanceof String s && s.isBlank()) return;
        where.append(clause);
        params.put(name, value instanceof String s ? s.trim() : value);
    }

    private boolean inRunningAttempt(UUID userId, UUID questionId) {
        return !views.runningAttempts(userId, List.of(questionId)).isEmpty();
    }

    private void requireNotInRunningAttempt(UUID userId, UUID questionId) {
        if (inRunningAttempt(userId, questionId)) {
            throw new BusinessException(HttpStatus.CONFLICT,
                    "Essa questão está num simulado em andamento. Termine o simulado para ver o gabarito.");
        }
    }
}
