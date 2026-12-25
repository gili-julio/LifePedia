package com.lifepedia.api.contest;

import com.lifepedia.api.contest.ContestDtos.Criterion;
import com.lifepedia.api.contest.ContestDtos.EssayFeedback;
import com.lifepedia.api.contest.ContestDtos.EssayView;
import com.lifepedia.api.contest.ContestDtos.ExamRef;
import com.lifepedia.api.contest.ContestDtos.MyState;
import com.lifepedia.api.contest.ContestDtos.OptionItem;
import com.lifepedia.api.contest.ContestDtos.QuestionView;
import com.lifepedia.api.contest.ContestDtos.Reveal;
import com.lifepedia.api.contest.ContestQuestion.Kind;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Monta as respostas das questões: prova de origem, o que a pessoa já fez, gabarito e JSON das colunas. */
@Component
public class ContestViews {

    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {
    };
    private static final TypeReference<List<OptionItem>> OPTIONS = new TypeReference<>() {
    };
    private static final TypeReference<List<Criterion>> CRITERIA = new TypeReference<>() {
    };

    private final ContestExamRepository exams;
    private final ContestAnswerRepository answers;
    private final ContestReviewRepository reviews;
    private final ContestEssayRepository essays;
    private final ContestAttemptRepository attempts;
    private final JsonMapper json;
    private final Clock clock;

    public ContestViews(ContestExamRepository exams, ContestAnswerRepository answers, ContestReviewRepository reviews,
                        ContestEssayRepository essays, ContestAttemptRepository attempts, JsonMapper json, Clock clock) {
        this.exams = exams;
        this.answers = answers;
        this.reviews = reviews;
        this.essays = essays;
        this.attempts = attempts;
        this.json = json;
        this.clock = clock;
    }

    /** Provas e situação da pessoa carregadas uma vez para a lista. */
    public record Context(Map<UUID, ContestExam> exams, Map<UUID, MyState> mine) {
    }

    Context context(UUID userId, Collection<ContestQuestion> questions) {
        Set<UUID> examIds = new HashSet<>();
        Set<UUID> ids = new HashSet<>();
        for (ContestQuestion q : questions) {
            ids.add(q.getId());
            if (q.getExamId() != null) examIds.add(q.getExamId());
        }
        Map<UUID, ContestExam> examMap = new HashMap<>();
        exams.findAllById(examIds).forEach(e -> examMap.put(e.getId(), e));
        Map<UUID, MyState> mine = new HashMap<>();
        if (userId != null && !ids.isEmpty()) {
            Map<UUID, List<ContestAnswer>> byQuestion = new LinkedHashMap<>();
            for (ContestAnswer a : answers.latest(userId, ids)) {
                byQuestion.computeIfAbsent(a.getQuestionId(), k -> new ArrayList<>()).add(a);
            }
            Set<UUID> inReview = new HashSet<>();
            reviews.findByUserIdAndQuestionIdIn(userId, ids).forEach(r -> inReview.add(r.getQuestionId()));
            Set<UUID> essayDone = new HashSet<>();
            essays.findByUserIdAndQuestionIdIn(userId, ids).forEach(e -> essayDone.add(e.getQuestionId()));
            Map<UUID, UUID> locked = runningAttempts(userId, ids);
            for (UUID id : ids) {
                List<ContestAnswer> list = byQuestion.getOrDefault(id, List.of());
                ContestAnswer last = list.isEmpty() ? null : list.getFirst();
                mine.put(id, new MyState(list.size(), last == null ? null : last.isCorrect(), last == null ? null : last.getAnswer(),
                        inReview.contains(id), essayDone.contains(id), locked.get(id)));
            }
        }
        return new Context(examMap, mine);
    }

    /** Questão → simulado da pessoa ainda valendo (aberto e dentro do tempo + tolerância) que a contém. */
    Map<UUID, UUID> runningAttempts(UUID userId, Collection<UUID> questionIds) {
        Map<UUID, UUID> running = new HashMap<>();
        if (questionIds.isEmpty()) return running;
        OffsetDateTime now = OffsetDateTime.now(clock);
        for (Object[] row : attempts.openWithQuestions(userId, questionIds)) {
            ContestAttempt attempt = (ContestAttempt) row[1];
            if (!now.isAfter(attempt.deadline().plusMinutes(ContestAttemptService.GRACE_MINUTES))) {
                running.putIfAbsent((UUID) row[0], attempt.getId());
            }
        }
        return running;
    }

    QuestionView view(ContestQuestion q, Context context) {
        Integer rate = q.getAnswersCount() == 0 ? null : Math.round(100f * q.getCorrectCount() / q.getAnswersCount());
        ContestExam exam = q.getExamId() == null ? null : context.exams().get(q.getExamId());
        MyState mine = context.mine().get(q.getId());
        ExamRef ref = ExamRef.from(exam);
        if (ref != null && mine != null && mine.lockedAttemptId() != null) ref = ref.withoutAnswers();
        return new QuestionView(q.getId(), q.getKind(), q.getOrigin(), q.getStatus(), q.getDifficulty(), q.getDiscipline(),
                strings(q.getSubjects()), q.getSupportText(), q.getStatement(), options(q.getOptions()), q.getNumber(),
                ref, q.getStyle(), q.getSourceNote(), q.isCancelled(), q.isOutdated(), q.getMaxLines(),
                q.getMaxPoints(), q.getAnswersCount(), rate, mine);
    }

    /** Gabarito e explicação; {@code distribution} = quantas respostas em cada letra. */
    Reveal reveal(ContestQuestion q, boolean distribution) {
        Map<String, Long> counts = null;
        if (distribution && q.getKind() != Kind.ESSAY) {
            counts = new LinkedHashMap<>();
            for (Object[] row : answers.distribution(q.getId())) counts.put((String) row[0], (Long) row[1]);
        }
        return new Reveal(q.getAnswer(), q.getExplanation(), q.getExpectedAnswer(), criteria(q.getCriteria()), counts);
    }

    EssayView essay(ContestEssay e) {
        if (e == null) return null;
        EssayFeedback feedback;
        try {
            feedback = json.readValue(e.getFeedback(), EssayFeedback.class);
        } catch (JacksonException ex) {
            feedback = new EssayFeedback(List.of(), List.of(), List.of(), null);
        }
        return new EssayView(e.getId(), e.getQuestionId(), e.getText(), e.getScore(), e.getMaxPoints(), feedback, e.getCreatedAt());
    }

    List<String> strings(String value) {
        return read(value, STRINGS);
    }

    List<OptionItem> options(String value) {
        return read(value, OPTIONS);
    }

    List<Criterion> criteria(String value) {
        return read(value, CRITERIA);
    }

    String write(Object value) {
        return json.writeValueAsString(value);
    }

    private <T> List<T> read(String value, TypeReference<List<T>> type) {
        if (value == null || value.isBlank()) return List.of();
        try {
            return json.readValue(value, type).stream().filter(Objects::nonNull).toList();
        } catch (JacksonException e) {
            return List.of();
        }
    }
}
