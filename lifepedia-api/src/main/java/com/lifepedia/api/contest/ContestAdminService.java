package com.lifepedia.api.contest;

import com.lifepedia.api.admin.AuditEntry.Action;
import com.lifepedia.api.admin.AuditService;
import com.lifepedia.api.contest.ContestDtos.AdminQuestion;
import com.lifepedia.api.contest.ContestDtos.ClassifyRequest;
import com.lifepedia.api.contest.ContestDtos.ClassifyResult;
import com.lifepedia.api.contest.ContestDtos.Criterion;
import com.lifepedia.api.contest.ContestDtos.GenerateRequest;
import com.lifepedia.api.contest.ContestDtos.GenerateResult;
import com.lifepedia.api.contest.ContestDtos.ImportRequest;
import com.lifepedia.api.contest.ContestDtos.ImportResult;
import com.lifepedia.api.contest.ContestDtos.OptionItem;
import com.lifepedia.api.contest.ContestDtos.QuestionRequest;
import com.lifepedia.api.contest.ContestDtos.Settings;
import com.lifepedia.api.contest.ContestDtos.SettingsRequest;
import com.lifepedia.api.contest.ContestImporter.Parsed;
import com.lifepedia.api.contest.ContestQuestion.Difficulty;
import com.lifepedia.api.contest.ContestQuestion.Kind;
import com.lifepedia.api.contest.ContestQuestion.Origin;
import com.lifepedia.api.contest.ContestQuestion.Status;
import com.lifepedia.api.contest.ContestService.Filter;
import com.lifepedia.api.contest.ContestSettings.Limits;
import com.lifepedia.api.shared.BusinessException;
import com.lifepedia.api.shared.NotFoundException;
import com.lifepedia.api.shared.PageResponse;
import com.lifepedia.api.user.User;
import com.lifepedia.api.user.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Base de questões (só admin): importar do TechConcursos, gerar com IA, revisar rascunhos, editar e limites das correções. */
@Service
public class ContestAdminService {

    private final ContestQuestionRepository questions;
    private final ContestEssayRepository essays;
    private final ContestService contests;
    private final ContestImporter importer;
    private final ContestAiService ai;
    private final ContestSettings settings;
    private final ContestViews views;
    private final AuditService audit;
    private final UserRepository users;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public ContestAdminService(ContestQuestionRepository questions, ContestEssayRepository essays, ContestService contests,
                               ContestImporter importer, ContestAiService ai, ContestSettings settings, ContestViews views,
                               AuditService audit, UserRepository users, TransactionTemplate transaction, Clock clock) {
        this.questions = questions;
        this.essays = essays;
        this.contests = contests;
        this.importer = importer;
        this.ai = ai;
        this.settings = settings;
        this.views = views;
        this.audit = audit;
        this.users = users;
        this.transaction = transaction;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminQuestion> page(Filter filter, int page, int size, String sort) {
        return PageResponse.of(contests.search(null, filter, page, size, sort), list -> {
            ContestViews.Context context = views.context(null, list);
            return list.stream().map(q -> admin(q, context)).toList();
        });
    }

    @Transactional(readOnly = true)
    public AdminQuestion get(UUID id) {
        ContestQuestion q = find(id);
        return admin(q, views.context(null, List.of(q)));
    }

    @Transactional
    public AdminQuestion create(UUID actorId, QuestionRequest request) {
        ContestQuestion q = new ContestQuestion(Origin.ORIGINAL, Status.PUBLISHED, actorId);
        apply(q, request);
        q.setSource(null, null, null, request.sourceNote() == null || request.sourceNote().isBlank()
                ? "Questão inédita - LifePedia" : request.sourceNote().trim());
        questions.save(q);
        audit.record(actor(actorId), Action.CONTEST_EDITED, null, "Criou questão de " + q.getDiscipline());
        return admin(q, views.context(null, List.of(q)));
    }

    @Transactional
    public AdminQuestion update(UUID actorId, UUID id, QuestionRequest request) {
        ContestQuestion q = find(id);
        apply(q, request);
        if (request.sourceNote() != null) {
            q.setSource(q.getExamId(), q.getNumber(), q.getStyle(), request.sourceNote().isBlank() ? null : request.sourceNote().trim());
        }
        audit.record(actor(actorId), Action.CONTEST_EDITED, null, "Editou questão de " + q.getDiscipline());
        return admin(q, views.context(null, List.of(q)));
    }

    @Transactional
    public AdminQuestion setStatus(UUID actorId, UUID id, Status status) {
        ContestQuestion q = find(id);
        q.setStatus(status);
        audit.record(actor(actorId), Action.CONTEST_EDITED, null,
                (status == Status.PUBLISHED ? "Publicou" : "Voltou para rascunho") + " questão de " + q.getDiscipline());
        return admin(q, views.context(null, List.of(q)));
    }

    @Transactional
    public void delete(UUID actorId, UUID id) {
        ContestQuestion q = find(id);
        questions.delete(q);
        audit.record(actor(actorId), Action.CONTEST_EDITED, null, "Excluiu questão de " + q.getDiscipline());
    }

    @Transactional
    public ImportResult importFiles(UUID actorId, ImportRequest request) {
        List<String> warnings = new ArrayList<>();
        List<Parsed> parsed = new ArrayList<>();
        request.files().forEach(file -> parsed.addAll(importer.parse(file, Origin.ORIGINAL, warnings)));
        boolean dryRun = Boolean.TRUE.equals(request.dryRun());
        ImportResult result = importer.apply(parsed, Status.PUBLISHED, actorId, dryRun, warnings);
        if (!dryRun) {
            audit.record(actor(actorId), Action.CONTEST_IMPORTED, null, request.files().size() + " arquivo(s): " + result.created()
                    + " novas, " + result.updated() + " atualizadas, " + result.skipped() + " repetidas");
        }
        return result;
    }

    /** Gera com a IA fora de transação; as questões entram como rascunho. */
    public GenerateResult generate(UUID actorId, GenerateRequest request) {
        List<Parsed> parsed = ai.generate(actorId, request, new ArrayList<>());
        return transaction.execute(status -> {
            ImportResult result = importer.apply(parsed, Status.DRAFT, actorId, false, new ArrayList<>());
            audit.record(actor(actorId), Action.CONTEST_GENERATED, null, result.created() + " de " + request.discipline() + " ("
                    + request.board() + ")");
            return new GenerateResult(result.created());
        });
    }

    /** A IA classifica a dificuldade das objetivas que ainda estão com a padrão. */
    public ClassifyResult classify(UUID actorId, ClassifyRequest request) {
        String discipline = request.discipline() == null || request.discipline().isBlank() ? null : request.discipline().trim();
        List<ContestQuestion> list = questions.unclassified(discipline, PageRequest.of(0, request.limit()));
        if (list.isEmpty()) return new ClassifyResult(0, questions.countUnclassified());
        Map<Integer, Difficulty> result = ai.classify(actorId, list);
        Integer done = transaction.execute(status -> {
            int count = 0;
            for (Map.Entry<Integer, Difficulty> entry : result.entrySet()) {
                ContestQuestion q = questions.findById(list.get(entry.getKey()).getId()).orElse(null);
                if (q == null || q.isDifficultySet()) continue;
                q.setBaseDifficulty(entry.getValue(), true);
                count++;
            }
            audit.record(actor(actorId), Action.CONTEST_EDITED, null, "Classificou a dificuldade de " + count + " questões com a IA");
            return count;
        });
        return new ClassifyResult(done == null ? 0 : done, questions.countUnclassified());
    }

    @Transactional(readOnly = true)
    public Settings settings() {
        Limits limits = settings.limits();
        OffsetDateTime now = OffsetDateTime.now(clock);
        return new Settings(limits.day(), limits.month(), essays.countByCreatedAtAfter(now.minusDays(1)),
                essays.countByCreatedAtAfter(now.minusDays(30)), ai.enabled(), questions.countByStatus(Status.PUBLISHED),
                questions.countByStatus(Status.DRAFT), questions.countEssays(), questions.countUnclassified());
    }

    @Transactional
    public Settings updateSettings(UUID actorId, SettingsRequest request) {
        settings.update(request.essayDayLimit(), request.essayMonthLimit());
        audit.record(actor(actorId), Action.CONTEST_SETTINGS, null,
                "Correções de discursiva: " + request.essayDayLimit() + " por dia, " + request.essayMonthLimit() + " em 30 dias");
        return settings();
    }

    private void apply(ContestQuestion q, QuestionRequest r) {
        List<OptionItem> options = r.kind() == Kind.MULTIPLE_CHOICE && r.options() != null ? r.options() : List.of();
        String answer = r.answer() == null || r.answer().isBlank() ? null : r.answer();
        boolean cancelled = Boolean.TRUE.equals(r.cancelled());
        switch (r.kind()) {
            case MULTIPLE_CHOICE -> {
                if (options.size() < 2) throw new BusinessException(HttpStatus.BAD_REQUEST, "Ao menos 2 alternativas.");
                if (options.stream().map(OptionItem::letter).distinct().count() != options.size()) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "Letras repetidas nas alternativas.");
                }
                if (cancelled) answer = "X";
                String key = answer;
                if (!"X".equals(key) && options.stream().noneMatch(o -> o.letter().equals(key))) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "O gabarito precisa ser uma das alternativas.");
                }
            }
            case TRUE_FALSE -> {
                if (cancelled) answer = "X";
                if (!"C".equals(answer) && !"E".equals(answer) && !"X".equals(answer)) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "Gabarito de Certo/Errado: C ou E.");
                }
            }
            case ESSAY -> {
                answer = null;
                if (r.expectedAnswer() == null || r.expectedAnswer().isBlank()) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "Escreva o padrão de resposta da discursiva.");
                }
                if (r.criteria() == null || r.criteria().isEmpty()) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "Informe os critérios de correção.");
                }
            }
            default -> throw new BusinessException(HttpStatus.BAD_REQUEST, "Tipo inválido.");
        }
        List<String> subjects = r.subjects() == null ? List.of() : r.subjects().stream().map(String::trim).distinct().toList();
        q.setContent(r.kind(), r.discipline().trim(), views.write(subjects), blank(r.supportText()), r.statement().trim(),
                views.write(options), answer, blank(r.explanation()));
        if (r.kind() == Kind.ESSAY) {
            BigDecimal max = r.criteria().stream().map(Criterion::points).reduce(BigDecimal.ZERO, BigDecimal::add);
            q.setEssay(r.expectedAnswer().trim(), views.write(r.criteria()), max, r.maxLines() == null ? 30 : r.maxLines());
        } else {
            q.setEssay(null, "[]", null, null);
        }
        q.setFlags(cancelled, Boolean.TRUE.equals(r.outdated()));
        String fingerprint = ContestImporter.fingerprint(q.getSupportText(), q.getStatement(), options);
        questions.findByFingerprint(fingerprint).filter(other -> !other.getId().equals(q.getId())).ifPresent(other -> {
            throw new BusinessException(HttpStatus.CONFLICT, "Já existe uma questão com esse mesmo texto.");
        });
        q.setFingerprint(fingerprint);
        if (q.getBaseDifficulty() != r.difficulty() || !q.isDifficultySet()) q.setBaseDifficulty(r.difficulty(), true);
    }

    private AdminQuestion admin(ContestQuestion q, ContestViews.Context context) {
        return new AdminQuestion(views.view(q, context), views.reveal(q, false), q.getBaseDifficulty(), q.isDifficultySet(),
                q.getCreatedAt());
    }

    private ContestQuestion find(UUID id) {
        return questions.findById(id).orElseThrow(() -> new NotFoundException("Questão não encontrada."));
    }

    private User actor(UUID id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("Usuário não encontrado."));
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
