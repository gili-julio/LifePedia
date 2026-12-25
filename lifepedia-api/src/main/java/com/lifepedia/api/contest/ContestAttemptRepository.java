package com.lifepedia.api.contest;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContestAttemptRepository extends JpaRepository<ContestAttempt, UUID> {

    Optional<ContestAttempt> findByIdAndUserId(UUID id, UUID userId);

    @Query(value = "select a from ContestAttempt a where a.userId = :userId",
            countQuery = "select count(a) from ContestAttempt a where a.userId = :userId")
    Page<ContestAttempt> page(UUID userId, Pageable pageable);

    Optional<ContestAttempt> findFirstByUserIdAndFinishedAtIsNullOrderByStartedAtDesc(UUID userId);

    List<ContestAttempt> findByUserIdOrderByStartedAtAsc(UUID userId);

    long countByUserIdAndFinishedAtIsNull(UUID userId);

    /** Simulados abertos da pessoa com alguma das questões: cada linha é {@code [questionId, simulado]}. */
    @Query("select i.questionId, a from ContestAttempt a, ContestAttemptItem i where i.attemptId = a.id and a.userId = :userId "
            + "and a.finishedAt is null and i.questionId in :questionIds")
    List<Object[]> openWithQuestions(UUID userId, Collection<UUID> questionIds);
}
