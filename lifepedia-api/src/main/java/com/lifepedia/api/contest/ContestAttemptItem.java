package com.lifepedia.api.contest;

import com.lifepedia.api.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

/** Questão dentro de um simulado, com a resposta marcada (ou o texto da discursiva). */
@Entity
@Table(name = "contest_attempt_items")
public class ContestAttemptItem extends BaseEntity {

    @Column(name = "attempt_id", nullable = false, updatable = false)
    private UUID attemptId;

    @Column(name = "question_id", nullable = false, updatable = false)
    private UUID questionId;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 80)
    private String block;

    @Column(length = 1)
    private String answer;

    @Column(nullable = false)
    private boolean marked;

    @Column(name = "essay_text")
    private String essayText;

    /** Acertou (objetiva, depois de terminar). */
    private Boolean correct;

    @Column(name = "essay_id")
    private UUID essayId;

    protected ContestAttemptItem() {
    }

    public ContestAttemptItem(UUID attemptId, UUID questionId, int position, String block) {
        this.attemptId = attemptId;
        this.questionId = questionId;
        this.position = position;
        this.block = block;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public void setMarked(boolean marked) {
        this.marked = marked;
    }

    public void setEssayText(String essayText) {
        this.essayText = essayText;
    }

    public void setCorrect(Boolean correct) {
        this.correct = correct;
    }

    public void setEssayId(UUID essayId) {
        this.essayId = essayId;
    }

    public UUID getAttemptId() {
        return attemptId;
    }

    public UUID getQuestionId() {
        return questionId;
    }

    public int getPosition() {
        return position;
    }

    public String getBlock() {
        return block;
    }

    public String getAnswer() {
        return answer;
    }

    public boolean isMarked() {
        return marked;
    }

    public String getEssayText() {
        return essayText;
    }

    public Boolean getCorrect() {
        return correct;
    }

    public UUID getEssayId() {
        return essayId;
    }
}
