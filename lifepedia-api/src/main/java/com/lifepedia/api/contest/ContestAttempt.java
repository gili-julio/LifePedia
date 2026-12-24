package com.lifepedia.api.contest;

import com.lifepedia.api.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Simulado de uma pessoa: questões sorteadas, cronômetro e correção só no fim. */
@Entity
@Table(name = "contest_attempts")
public class ContestAttempt extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "model_id")
    private UUID modelId;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(nullable = false)
    private boolean penalty;

    /** Regras de aprovação copiadas do modelo na criação, em JSON ({@link ContestRules.Rules}). */
    @Column(nullable = false)
    private String rules;

    @Column(name = "started_at", nullable = false)
    private OffsetDateTime startedAt;

    @Column(name = "finished_at")
    private OffsetDateTime finishedAt;

    protected ContestAttempt() {
    }

    public ContestAttempt(UUID userId, UUID modelId, String name, int durationMinutes, boolean penalty, String rules,
                          OffsetDateTime startedAt) {
        this.userId = userId;
        this.modelId = modelId;
        this.name = name;
        this.durationMinutes = durationMinutes;
        this.penalty = penalty;
        this.rules = rules;
        this.startedAt = startedAt;
    }

    /** Hora em que o tempo acaba. */
    public OffsetDateTime deadline() {
        return startedAt.plusMinutes(durationMinutes);
    }

    public void finish(OffsetDateTime at) {
        this.finishedAt = at;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getModelId() {
        return modelId;
    }

    public String getName() {
        return name;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public boolean isPenalty() {
        return penalty;
    }

    public String getRules() {
        return rules;
    }

    public OffsetDateTime getStartedAt() {
        return startedAt;
    }

    public OffsetDateTime getFinishedAt() {
        return finishedAt;
    }
}
