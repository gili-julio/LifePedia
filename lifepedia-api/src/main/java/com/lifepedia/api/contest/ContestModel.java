package com.lifepedia.api.contest;

import com.lifepedia.api.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Modelo de simulado no formato de uma banca: blocos de disciplinas, discursivas, tempo e regras de aprovação. */
@Entity
@Table(name = "contest_models")
public class ContestModel extends BaseEntity {

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 40)
    private String board;

    @Column(length = 500)
    private String description;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    /** Estilo Cebraspe: erro em Certo/Errado anula um acerto. */
    @Column(nullable = false)
    private boolean penalty;

    /** Blocos em JSON ({@code [{label, disciplines, count, minCorrect}]}). */
    @Column(nullable = false)
    private String blocks;

    @Column(nullable = false)
    private int essays;

    /** Pontos de cada discursiva. */
    @Column(name = "essay_points", nullable = false, precision = 5, scale = 2)
    private BigDecimal essayPoints;

    /** Mínimo na soma das discursivas. */
    @Column(name = "essay_min", precision = 5, scale = 2)
    private BigDecimal essayMin;

    /** Mínimo de acertos nas objetivas. */
    @Column(name = "min_correct")
    private Integer minCorrect;

    @Column(nullable = false)
    private int position;

    protected ContestModel() {
    }

    public String getName() {
        return name;
    }

    public String getBoard() {
        return board;
    }

    public String getDescription() {
        return description;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public boolean isPenalty() {
        return penalty;
    }

    public String getBlocks() {
        return blocks;
    }

    public int getEssays() {
        return essays;
    }

    public BigDecimal getEssayPoints() {
        return essayPoints;
    }

    public BigDecimal getEssayMin() {
        return essayMin;
    }

    public Integer getMinCorrect() {
        return minCorrect;
    }

    public int getPosition() {
        return position;
    }
}
