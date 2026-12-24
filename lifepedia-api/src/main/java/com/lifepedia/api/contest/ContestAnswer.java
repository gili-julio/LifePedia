package com.lifepedia.api.contest;

import com.lifepedia.api.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

/** Resposta a uma questão objetiva (treino ou simulado terminado): base do desempenho e da revisão. */
@Entity
@Table(name = "contest_answers")
public class ContestAnswer extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "question_id", nullable = false, updatable = false)
    private UUID questionId;

    @Column(name = "attempt_id", updatable = false)
    private UUID attemptId;

    @Column(nullable = false, length = 1, updatable = false)
    private String answer;

    @Column(nullable = false, updatable = false)
    private boolean correct;

    protected ContestAnswer() {
    }

    public ContestAnswer(UUID userId, UUID questionId, UUID attemptId, String answer, boolean correct) {
        this.userId = userId;
        this.questionId = questionId;
        this.attemptId = attemptId;
        this.answer = answer;
        this.correct = correct;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getQuestionId() {
        return questionId;
    }

    public UUID getAttemptId() {
        return attemptId;
    }

    public String getAnswer() {
        return answer;
    }

    public boolean isCorrect() {
        return correct;
    }
}
