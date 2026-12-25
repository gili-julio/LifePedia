package com.lifepedia.api.contest;

import com.lifepedia.api.contest.ContestQuestion.Difficulty;
import com.lifepedia.api.contest.ContestQuestion.Kind;
import com.lifepedia.api.contest.ContestQuestion.Origin;
import com.lifepedia.api.contest.ContestQuestion.Status;
import com.lifepedia.api.contest.ContestRules.Result;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ContestDtos {

    private ContestDtos() {
    }

    /** Situação da questão para quem vê: todas, não resolvidas, erradas na última vez ou acertadas na última vez. */
    public enum Mine { ALL, NEW, WRONG, RIGHT }

    public record OptionItem(@NotBlank(message = "Alternativa sem letra.") @Pattern(regexp = "[A-E]", message = "Letra de A a E.")
                             String letter,
                             @NotBlank(message = "Alternativa sem texto.") @Size(max = 4000, message = "Alternativa longa demais.")
                             String text) {
    }

    public record Criterion(@NotBlank(message = "Critério sem nome.") @Size(max = 200, message = "Critério longo demais.") String name,
                            @NotNull(message = "Pontos do critério.") @DecimalMin(value = "0.1", message = "Pontos acima de zero.")
                            @DecimalMax(value = "100", message = "Até 100 pontos.") BigDecimal points) {
    }

    public record ExamRef(UUID id, String board, String boardName, String agency, String agencyName, String role, int year,
                          String name, String examUrl, String answersUrl) {

        static ExamRef from(ContestExam e) {
            return e == null ? null : new ExamRef(e.getId(), e.getBoard(), e.getBoardName(), e.getAgency(), e.getAgencyName(),
                    e.getRole(), e.getYear(), e.getName(), e.getExamUrl(), e.getAnswersUrl());
        }

        /** Sem o link do gabarito oficial (questão num simulado em andamento). */
        ExamRef withoutAnswers() {
            return new ExamRef(id, board, boardName, agency, agencyName, role, year, name, examUrl, null);
        }
    }

    /**
     * O que a pessoa já fez na questão.
     *
     * @param lastCorrect nulo = nunca respondeu
     */
    /** {@code lockedAttemptId}: simulado em andamento da pessoa com a questão (gabarito fechado até terminar). */
    public record MyState(int answered, Boolean lastCorrect, String lastAnswer, boolean inReview, boolean essayDone,
                          UUID lockedAttemptId) {
    }

    /**
     * Questão sem gabarito (para resolver).
     *
     * @param correctRate % de acerto de quem respondeu (nulo sem respostas)
     */
    public record QuestionView(UUID id, Kind kind, Origin origin, Status status, Difficulty difficulty, String discipline,
                               List<String> subjects, String supportText, String statement, List<OptionItem> options,
                               Integer number, ExamRef exam, String style, String sourceNote, boolean cancelled,
                               boolean outdated, Integer maxLines, BigDecimal maxPoints, int answersCount, Integer correctRate,
                               MyState mine) {
    }

    /** Gabarito e explicação, só depois de responder (ou no simulado terminado). */
    public record Reveal(String answer, String explanation, String expectedAnswer, List<Criterion> criteria,
                         Map<String, Long> distribution) {
    }

    public record AnswerRequest(@NotBlank(message = "Escolha uma resposta.") @Pattern(regexp = "[A-E]", message = "Resposta inválida.")
                                String answer) {
    }

    /** @param reviewDue dia em que a questão volta na revisão (nulo = fora da fila) */
    public record AnswerResult(boolean correct, Reveal reveal, LocalDate reviewDue) {
    }

    public record Facet(String value, long count) {
    }

    /** Opções dos filtros, contadas só entre as publicadas. */
    public record Options(List<Facet> disciplines, Map<String, List<Facet>> subjects, List<Facet> boards, List<Integer> years,
                          List<ExamRef> exams, long total, long essays) {
    }

    public record EssayRequest(@NotBlank(message = "Escreva a resposta.") @Size(max = 8000, message = "Resposta com até 8000 caracteres.")
                               String text) {
    }

    public record CriterionScore(String name, BigDecimal score, BigDecimal max, String comment) {
    }

    public record EssayFeedback(List<CriterionScore> criteria, List<String> strengths, List<String> missing, String summary) {
    }

    public record EssayView(UUID id, UUID questionId, String text, BigDecimal score, BigDecimal maxPoints, EssayFeedback feedback,
                            OffsetDateTime createdAt) {
    }

    /**
     * Correções da discursiva pela IA.
     *
     * @param unlimited admin: o limite por pessoa não vale
     */
    public record EssayQuota(boolean enabled, boolean unlimited, long dayUsed, int dayLimit, long monthUsed, int monthLimit) {
    }

    public record EssayResult(EssayView essay, Reveal reveal, EssayQuota quota) {
    }

    /** Questão com as correções de discursiva da pessoa (a mais nova primeiro). */
    /** @param revealLocked questão num simulado em andamento da pessoa: gabarito só depois de terminar */
    public record QuestionDetail(QuestionView question, Reveal reveal, List<EssayView> essays, EssayQuota quota, boolean revealLocked) {
    }

    public record BlockView(String label, List<String> disciplines, int count, Integer minCorrect, long available) {
    }

    /** Modelo de simulado com quantas questões a base tem para cada bloco. */
    public record ModelView(UUID id, String name, String board, String description, int durationMinutes, boolean penalty,
                            List<BlockView> blocks, int essays, BigDecimal essayPoints, BigDecimal essayMin, Integer minCorrect,
                            long essaysAvailable) {
    }

    public record CustomBlock(@NotEmpty(message = "Escolha ao menos uma disciplina.") @Size(max = 20) List<@NotBlank String> disciplines,
                              @Min(value = 1, message = "Ao menos 1 questão.") @Max(value = 100, message = "Até 100 questões por bloco.")
                              int count) {
    }

    /**
     * Simulado novo: pelo modelo ({@code modelId}) ou montado pela pessoa ({@code blocks}).
     *
     * @param kind     só no montado: {@code MULTIPLE_CHOICE} ou {@code TRUE_FALSE} (nulo = os dois)
     * @param onlyNew  só questões que a pessoa ainda não respondeu
     */
    public record AttemptRequest(UUID modelId,
                                 @Size(max = 160, message = "Nome com até 160 caracteres.") String name,
                                 @Size(max = 10, message = "Até 10 blocos.") List<@Valid CustomBlock> blocks,
                                 @Min(0) @Max(value = 5, message = "Até 5 discursivas.") Integer essays,
                                 @Min(value = 5, message = "Ao menos 5 minutos.") @Max(value = 600, message = "Até 10 horas.")
                                 Integer durationMinutes,
                                 Boolean penalty, Kind kind, Difficulty difficulty, Boolean onlyNew) {
    }

    public record ItemUpdate(@Pattern(regexp = "[A-E]?", message = "Resposta inválida.") String answer, Boolean marked,
                             @Size(max = 8000, message = "Resposta com até 8000 caracteres.") String essayText) {
    }

    public record ItemView(UUID id, int position, String block, QuestionView question, String answer, boolean marked,
                           String essayText, Boolean correct, Reveal reveal, EssayView essay) {
    }

    /** @param result só no simulado terminado */
    public record AttemptSummary(UUID id, String name, UUID modelId, OffsetDateTime startedAt, OffsetDateTime deadline,
                                 OffsetDateTime finishedAt, int questions, int answered, Result result) {
    }

    /** @param now hora do servidor, para o cronômetro não depender do relógio do aparelho */
    public record AttemptDetail(UUID id, String name, UUID modelId, int durationMinutes, boolean penalty, OffsetDateTime startedAt,
                                OffsetDateTime deadline, OffsetDateTime finishedAt, OffsetDateTime now, List<ItemView> items,
                                Result result, List<String> warnings, EssayQuota quota) {
    }

    public record DisciplineStat(String discipline, long answered, long correct, int rate) {
    }

    public record SubjectStat(String discipline, String subject, long answered, long correct, int rate) {
    }

    public record WeekStat(LocalDate week, long answered, long correct) {
    }

    /**
     * Desempenho da pessoa no período.
     *
     * @param streak dias seguidos com questão resolvida (até hoje ou ontem)
     * @param weak   assuntos com mais erros (pelo menos 3 respostas), pior primeiro
     */
    public record Stats(int days, long answered, long correct, Integer rate, long today, int dailyGoal, int streak,
                        List<DisciplineStat> disciplines, List<SubjectStat> weak, List<WeekStat> weeks, long reviewsDue,
                        long essays, Integer essayRate) {
    }

    public record ReviewItem(QuestionView question, int stage, LocalDate dueOn) {
    }

    public record Reviews(long due, long upcoming, List<ReviewItem> items) {
    }

    public record PlanDiscipline(@NotBlank(message = "Disciplina sem nome.") @Size(max = 80) String name,
                                 @Min(value = 1, message = "Peso de 1 a 10.") @Max(value = 10, message = "Peso de 1 a 10.") int weight) {
    }

    public record PlanRequest(@NotBlank(message = "Dê um nome ao plano.") @Size(max = 160) String name,
                              UUID modelId, LocalDate examDate,
                              @Min(value = 1, message = "Meta de 1 a 500 questões por dia.")
                              @Max(value = 500, message = "Meta de 1 a 500 questões por dia.") int dailyGoal,
                              @NotEmpty(message = "Escolha ao menos uma disciplina.") @Size(max = 20, message = "Até 20 disciplinas.")
                              List<@Valid PlanDiscipline> disciplines) {
    }

    public record WeekGoal(String discipline, int target, long done) {
    }

    /** @param daysLeft dias até a prova (nulo sem data) */
    public record PlanView(UUID id, String name, UUID modelId, LocalDate examDate, Integer daysLeft, int dailyGoal,
                           List<PlanDiscipline> disciplines, LocalDate weekStart, List<WeekGoal> week, boolean tasksCreated) {
    }

    public record TasksCreated(int created) {
    }

    /** Resumo para o Início. */
    public record Summary(long today, int dailyGoal, long reviewsDue, PlanView plan, UUID openAttemptId) {
    }

    /** Questão inteira, para o admin revisar e editar. */
    public record AdminQuestion(QuestionView question, Reveal reveal, Difficulty baseDifficulty, boolean difficultySet,
                                OffsetDateTime createdAt) {
    }

    public record QuestionRequest(
            @NotNull(message = "Escolha o tipo.") Kind kind,
            @NotBlank(message = "Escolha a disciplina.") @Size(max = 80) String discipline,
            @Size(max = 10, message = "Até 10 assuntos.") List<@NotBlank @Size(max = 120) String> subjects,
            @Size(max = 20000, message = "Texto de apoio longo demais.") String supportText,
            @NotBlank(message = "Escreva o enunciado.") @Size(max = 20000, message = "Enunciado longo demais.") String statement,
            @Size(max = 5, message = "Até 5 alternativas.") List<@Valid OptionItem> options,
            @Pattern(regexp = "[A-EX]?", message = "Gabarito inválido.") String answer,
            @Size(max = 20000, message = "Explicação longa demais.") String explanation,
            @Size(max = 20000, message = "Padrão de resposta longo demais.") String expectedAnswer,
            @Size(max = 10, message = "Até 10 critérios.") List<@Valid Criterion> criteria,
            @Min(value = 5, message = "De 5 a 200 linhas.") @Max(value = 200, message = "De 5 a 200 linhas.") Integer maxLines,
            @NotNull(message = "Escolha a dificuldade.") Difficulty difficulty,
            Boolean cancelled, Boolean outdated,
            @Size(max = 200) String sourceNote) {
    }

    /**
     * Arquivos JSON no formato do TechConcursos ({@code prova}, {@code fonte}, {@code questoes}), com os extras da discursiva.
     *
     * @param dryRun só conta, sem gravar
     */
    public record ImportRequest(@NotEmpty(message = "Escolha ao menos um arquivo.") @Size(max = 60, message = "Até 60 arquivos.")
                                List<@NotNull JsonNode> files, Boolean dryRun) {
    }

    public record ImportResult(int created, int updated, int skipped, int exams, List<String> warnings) {
    }

    public record GenerateRequest(@NotNull(message = "Escolha o tipo.") Kind kind,
                                  @NotBlank(message = "Escolha a disciplina.") @Size(max = 80) String discipline,
                                  @Size(max = 160) String subject,
                                  @NotNull(message = "Escolha a dificuldade.") Difficulty difficulty,
                                  @NotBlank(message = "Escolha a banca.") @Size(max = 40) String board,
                                  @Min(value = 1, message = "De 1 a 10 questões.") @Max(value = 10, message = "De 1 a 10 questões.")
                                  int count) {
    }

    public record GenerateResult(int created) {
    }

    public record ClassifyRequest(@Size(max = 80) String discipline,
                                  @Min(value = 1, message = "De 1 a 30 questões.") @Max(value = 30, message = "De 1 a 30 questões.")
                                  int limit) {
    }

    /** @param remaining questões que ainda estão com a dificuldade padrão */
    public record ClassifyResult(int classified, long remaining) {
    }

    public record SettingsRequest(
            @Min(value = 0, message = "Limite de 0 a 100 por dia.") @Max(value = 100, message = "Limite de 0 a 100 por dia.")
            int essayDayLimit,
            @Min(value = 0, message = "Limite de 0 a 1000 por mês.") @Max(value = 1000, message = "Limite de 0 a 1000 por mês.")
            int essayMonthLimit) {
    }

    /** Limites das correções e números da base (só contagens). */
    public record Settings(int essayDayLimit, int essayMonthLimit, long corrections24h, long corrections30d, boolean aiEnabled,
                           long published, long drafts, long essays, long unclassified) {
    }

    /** Arquivo da conta: plano, simulados e respostas (só registro). */
    public record ContestExport(PlanExport plan, List<AttemptExport> attempts, List<AnswerExport> answers, List<EssayExport> essays) {
    }

    public record PlanExport(String name, LocalDate examDate, int dailyGoal, List<PlanDiscipline> disciplines) {
    }

    public record AttemptExport(String name, OffsetDateTime startedAt, OffsetDateTime finishedAt, int questions, int correct) {
    }

    public record AnswerExport(UUID questionId, String discipline, String answer, boolean correct, OffsetDateTime at) {
    }

    public record EssayExport(UUID questionId, BigDecimal score, BigDecimal maxPoints, OffsetDateTime at) {
    }
}
