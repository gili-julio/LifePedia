package com.lifepedia.api.contest;

import com.lifepedia.api.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

/** Plano até a prova: concurso alvo, data, meta diária e peso de cada disciplina (um por pessoa). */
@Entity
@Table(name = "contest_plans")
public class ContestPlan extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "model_id")
    private UUID modelId;

    @Column(name = "exam_date")
    private LocalDate examDate;

    @Column(name = "daily_goal", nullable = false)
    private int dailyGoal;

    /** Disciplinas em JSON ({@code [{name, weight}]}). */
    @Column(nullable = false)
    private String disciplines;

    /** Segunda-feira da semana em que as metas viraram tarefas. */
    @Column(name = "tasks_week")
    private LocalDate tasksWeek;

    protected ContestPlan() {
    }

    public ContestPlan(UUID userId) {
        this.userId = userId;
    }

    public void update(String name, UUID modelId, LocalDate examDate, int dailyGoal, String disciplines) {
        this.name = name;
        this.modelId = modelId;
        this.examDate = examDate;
        this.dailyGoal = dailyGoal;
        this.disciplines = disciplines;
    }

    public void setTasksWeek(LocalDate tasksWeek) {
        this.tasksWeek = tasksWeek;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public UUID getModelId() {
        return modelId;
    }

    public LocalDate getExamDate() {
        return examDate;
    }

    public int getDailyGoal() {
        return dailyGoal;
    }

    public String getDisciplines() {
        return disciplines;
    }

    public LocalDate getTasksWeek() {
        return tasksWeek;
    }
}
