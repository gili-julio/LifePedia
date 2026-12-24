package com.lifepedia.api.contest;

import com.lifepedia.api.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Prova oficial de onde vieram questões da base (banca, órgão, cargo e ano). */
@Entity
@Table(name = "contest_exams")
public class ContestExam extends BaseEntity {

    @Column(nullable = false, length = 40)
    private String board;

    @Column(name = "board_name", nullable = false, length = 120)
    private String boardName;

    @Column(nullable = false, length = 40)
    private String agency;

    @Column(name = "agency_name", nullable = false, length = 160)
    private String agencyName;

    @Column(nullable = false, length = 200)
    private String role;

    @Column(nullable = false)
    private int year;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 12)
    private String level;

    @Column(name = "exam_url", length = 500)
    private String examUrl;

    @Column(name = "answers_url", length = 500)
    private String answersUrl;

    protected ContestExam() {
    }

    public ContestExam(String board, String agency, String role, int year, String name) {
        this.board = board;
        this.agency = agency;
        this.role = role;
        this.year = year;
        this.name = name;
    }

    public void setDetails(String boardName, String agencyName, String level, String examUrl, String answersUrl) {
        this.boardName = boardName;
        this.agencyName = agencyName;
        this.level = level;
        this.examUrl = examUrl;
        this.answersUrl = answersUrl;
    }

    public String getBoard() {
        return board;
    }

    public String getBoardName() {
        return boardName;
    }

    public String getAgency() {
        return agency;
    }

    public String getAgencyName() {
        return agencyName;
    }

    public String getRole() {
        return role;
    }

    public int getYear() {
        return year;
    }

    public String getName() {
        return name;
    }

    public String getLevel() {
        return level;
    }

    public String getExamUrl() {
        return examUrl;
    }

    public String getAnswersUrl() {
        return answersUrl;
    }
}
