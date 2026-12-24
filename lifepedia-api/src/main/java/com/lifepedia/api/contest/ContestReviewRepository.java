package com.lifepedia.api.contest;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContestReviewRepository extends JpaRepository<ContestReview, UUID> {

    Optional<ContestReview> findByUserIdAndQuestionId(UUID userId, UUID questionId);

    List<ContestReview> findByUserIdAndQuestionIdIn(UUID userId, Collection<UUID> questionIds);

    @Query("select r from ContestReview r where r.userId = :userId and r.dueOn <= :today order by r.dueOn, r.createdAt, r.id")
    List<ContestReview> due(UUID userId, LocalDate today, Pageable page);

    long countByUserIdAndDueOnLessThanEqual(UUID userId, LocalDate today);

    long countByUserIdAndDueOnGreaterThan(UUID userId, LocalDate today);
}
