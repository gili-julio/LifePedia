package com.lifepedia.api.contest;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ContestExamRepository extends JpaRepository<ContestExam, UUID> {

    Optional<ContestExam> findByBoardAndAgencyAndRoleAndYearAndName(String board, String agency, String role, int year, String name);
}
