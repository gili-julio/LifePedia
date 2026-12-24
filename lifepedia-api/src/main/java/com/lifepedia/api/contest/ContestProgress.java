package com.lifepedia.api.contest;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.UUID;

/** Grava a resposta de uma objetiva: conta a 1ª de cada pessoa na dificuldade e move a fila de revisão. */
@Component
public class ContestProgress {

    private final ContestAnswerRepository answers;
    private final ContestReviewRepository reviews;

    public ContestProgress(ContestAnswerRepository answers, ContestReviewRepository reviews) {
        this.answers = answers;
        this.reviews = reviews;
    }

    /** @return dia em que a questão volta na revisão (nulo = fora da fila) */
    LocalDate record(UUID userId, ContestQuestion question, UUID attemptId, String answer, boolean correct, LocalDate today) {
        if (!answers.existsByUserIdAndQuestionId(userId, question.getId())) question.countAnswer(correct);
        answers.save(new ContestAnswer(userId, question.getId(), attemptId, answer, correct));
        ContestReview review = reviews.findByUserIdAndQuestionId(userId, question.getId()).orElse(null);
        if (review == null) {
            if (correct) return null;
            review = new ContestReview(userId, question.getId());
            review.schedule(0, today.plusDays(ContestRules.REVIEW_DAYS[0]));
            return reviews.save(review).getDueOn();
        }
        if (correct && review.getDueOn().isAfter(today)) return review.getDueOn();
        Integer next = ContestRules.nextStage(review.getStage(), correct);
        if (next == null) {
            reviews.delete(review);
            return null;
        }
        review.schedule(next, today.plusDays(ContestRules.REVIEW_DAYS[next]));
        return review.getDueOn();
    }
}
