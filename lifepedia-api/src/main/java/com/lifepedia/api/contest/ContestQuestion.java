package com.lifepedia.api.contest;

import com.lifepedia.api.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

/** Questão da base do app: objetiva (A a E ou Certo/Errado) ou discursiva, de prova oficial, inédita ou gerada pela IA. */
@Entity
@Table(name = "contest_questions")
public class ContestQuestion extends BaseEntity {

    public enum Kind { MULTIPLE_CHOICE, TRUE_FALSE, ESSAY }

    /** Rascunho = gerada pela IA esperando revisão de um admin; só publicada aparece para as pessoas. */
    public enum Status { PUBLISHED, DRAFT }

    /** Prova oficial, inédita (autoral) ou gerada pelo LifePedia. */
    public enum Origin { EXAM, ORIGINAL, GENERATED }

    public enum Difficulty { EASY, MEDIUM, HARD }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Kind kind;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Status status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Origin origin;

    @Column(name = "exam_id")
    private UUID examId;

    private Integer number;

    @Column(nullable = false, length = 80)
    private String discipline;

    /** Assuntos em JSON (lista de textos). */
    @Column(nullable = false)
    private String subjects = "[]";

    @Column(name = "support_text")
    private String supportText;

    @Column(nullable = false)
    private String statement;

    /** Alternativas em JSON ({@code [{letter, text}]}); vazio em Certo/Errado e discursiva. */
    @Column(nullable = false)
    private String options = "[]";

    /** A a E, C ou E; X = anulada; nulo na discursiva. */
    @Column(length = 1)
    private String answer;

    private String explanation;

    @Column(name = "expected_answer")
    private String expectedAnswer;

    /** Critérios da discursiva em JSON ({@code [{name, points}]}). */
    @Column(nullable = false)
    private String criteria = "[]";

    @Column(name = "max_points", precision = 5, scale = 2)
    private BigDecimal maxPoints;

    @Column(name = "max_lines")
    private Integer maxLines;

    @Enumerated(EnumType.STRING)
    @Column(name = "base_difficulty", nullable = false, length = 8)
    private Difficulty baseDifficulty;

    /** A de base até ter respostas suficientes; depois, pelo índice de acerto ({@link ContestRules#difficulty}). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private Difficulty difficulty;

    /** Dificuldade dada na importação, pela IA ou por um admin (falso = média por padrão). */
    @Column(name = "difficulty_set", nullable = false)
    private boolean difficultySet;

    /** Banca do estilo (questão gerada). */
    @Column(length = 40)
    private String style;

    @Column(name = "source_note", length = 200)
    private String sourceNote;

    @Column(nullable = false)
    private boolean cancelled;

    @Column(nullable = false)
    private boolean outdated;

    @Column(name = "answers_count", nullable = false)
    private int answersCount;

    @Column(name = "correct_count", nullable = false)
    private int correctCount;

    @Column(nullable = false, length = 64)
    private String fingerprint;

    @Column(name = "created_by")
    private UUID createdBy;

    protected ContestQuestion() {
    }

    public ContestQuestion(Origin origin, Status status, UUID createdBy) {
        this.origin = origin;
        this.status = status;
        this.createdBy = createdBy;
    }

    public void setContent(Kind kind, String discipline, String subjects, String supportText, String statement, String options,
                           String answer, String explanation) {
        this.kind = kind;
        this.discipline = discipline;
        this.subjects = subjects;
        this.supportText = supportText;
        this.statement = statement;
        this.options = options;
        this.answer = answer;
        this.explanation = explanation;
    }

    public void setEssay(String expectedAnswer, String criteria, BigDecimal maxPoints, Integer maxLines) {
        this.expectedAnswer = expectedAnswer;
        this.criteria = criteria;
        this.maxPoints = maxPoints;
        this.maxLines = maxLines;
    }

    public void setSource(UUID examId, Integer number, String style, String sourceNote) {
        this.examId = examId;
        this.number = number;
        this.style = style;
        this.sourceNote = sourceNote;
    }

    public void setFlags(boolean cancelled, boolean outdated) {
        this.cancelled = cancelled;
        this.outdated = outdated;
    }

    /** Nova dificuldade de base; {@code set} = dada por alguém (não o padrão). */
    public void setBaseDifficulty(Difficulty value, boolean set) {
        this.baseDifficulty = value;
        this.difficultySet = set;
        this.difficulty = ContestRules.difficulty(value, answersCount, correctCount);
    }

    /** Conta a 1ª resposta de cada pessoa e ajusta a dificuldade. */
    public void countAnswer(boolean correct) {
        answersCount++;
        if (correct) correctCount++;
        difficulty = ContestRules.difficulty(baseDifficulty, answersCount, correctCount);
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public void setFingerprint(String fingerprint) {
        this.fingerprint = fingerprint;
    }

    public Kind getKind() {
        return kind;
    }

    public Status getStatus() {
        return status;
    }

    public Origin getOrigin() {
        return origin;
    }

    public UUID getExamId() {
        return examId;
    }

    public Integer getNumber() {
        return number;
    }

    public String getDiscipline() {
        return discipline;
    }

    public String getSubjects() {
        return subjects;
    }

    public String getSupportText() {
        return supportText;
    }

    public String getStatement() {
        return statement;
    }

    public String getOptions() {
        return options;
    }

    public String getAnswer() {
        return answer;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getExpectedAnswer() {
        return expectedAnswer;
    }

    public String getCriteria() {
        return criteria;
    }

    public BigDecimal getMaxPoints() {
        return maxPoints;
    }

    public Integer getMaxLines() {
        return maxLines;
    }

    public Difficulty getBaseDifficulty() {
        return baseDifficulty;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public boolean isDifficultySet() {
        return difficultySet;
    }

    public String getStyle() {
        return style;
    }

    public String getSourceNote() {
        return sourceNote;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public boolean isOutdated() {
        return outdated;
    }

    public int getAnswersCount() {
        return answersCount;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public String getFingerprint() {
        return fingerprint;
    }
}
