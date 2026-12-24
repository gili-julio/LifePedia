package com.lifepedia.api.contest;

import com.lifepedia.api.contest.ContestQuestion.Status;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContestQuestionRepository extends JpaRepository<ContestQuestion, UUID> {

    Optional<ContestQuestion> findByIdAndStatus(UUID id, Status status);

    Optional<ContestQuestion> findByFingerprint(String fingerprint);

    Optional<ContestQuestion> findByExamIdAndNumber(UUID examId, Integer number);

    long countByStatus(Status status);

    @Query("select count(q) from ContestQuestion q where q.status = 'PUBLISHED' and q.kind = 'ESSAY'")
    long countEssays();

    @Query("select count(q) from ContestQuestion q where q.difficultySet = false and q.kind <> 'ESSAY'")
    long countUnclassified();

    /** Objetivas ainda com a dificuldade padrão, para a IA classificar. */
    @Query("select q from ContestQuestion q where q.difficultySet = false and q.kind <> 'ESSAY' "
            + "and (:discipline is null or q.discipline = :discipline) order by q.createdAt, q.id")
    List<ContestQuestion> unclassified(String discipline, Pageable page);
}
