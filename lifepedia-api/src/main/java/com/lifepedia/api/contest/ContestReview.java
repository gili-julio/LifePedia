package com.lifepedia.api.contest;

import com.lifepedia.api.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

/** Questão errada na fila de revisão: volta em 1, 3, 7 e 15 dias ({@link ContestRules#REVIEW_DAYS}). */
@Entity
@Table(name = "contest_reviews")
public class ContestReview extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "question_id", nullable = false, updatable = false)
    private UUID questionId;

    @Column(nullable = false)
    private int stage;

    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;

    protected ContestReview() {
    }

    public ContestReview(UUID userId, UUID questionId) {
        this.userId = userId;
        this.questionId = questionId;
    }

    public void schedule(int stage, LocalDate dueOn) {
        this.stage = stage;
        this.dueOn = dueOn;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getQuestionId() {
        return questionId;
    }

    public int getStage() {
        return stage;
    }

    public LocalDate getDueOn() {
        return dueOn;
    }
}
