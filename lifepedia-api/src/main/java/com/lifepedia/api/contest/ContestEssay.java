package com.lifepedia.api.contest;

import com.lifepedia.api.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

/** Discursiva corrigida pela IA: o texto da pessoa, a nota e o retorno (cada uma conta no limite). */
@Entity
@Table(name = "contest_essays")
public class ContestEssay extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "question_id", nullable = false, updatable = false)
    private UUID questionId;

    @Column(nullable = false, updatable = false)
    private String text;

    @Column(nullable = false, precision = 5, scale = 2, updatable = false)
    private BigDecimal score;

    @Column(name = "max_points", nullable = false, precision = 5, scale = 2, updatable = false)
    private BigDecimal maxPoints;

    /** Retorno em JSON ({@link ContestDtos.EssayFeedback}). */
    @Column(nullable = false, updatable = false)
    private String feedback;

    protected ContestEssay() {
    }

    public ContestEssay(UUID userId, UUID questionId, String text, BigDecimal score, BigDecimal maxPoints, String feedback) {
        this.userId = userId;
        this.questionId = questionId;
        this.text = text;
        this.score = score;
        this.maxPoints = maxPoints;
        this.feedback = feedback;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getQuestionId() {
        return questionId;
    }

    public String getText() {
        return text;
    }

    public BigDecimal getScore() {
        return score;
    }

    public BigDecimal getMaxPoints() {
        return maxPoints;
    }

    public String getFeedback() {
        return feedback;
    }
}
