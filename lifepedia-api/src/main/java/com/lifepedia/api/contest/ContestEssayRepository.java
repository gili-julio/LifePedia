package com.lifepedia.api.contest;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ContestEssayRepository extends JpaRepository<ContestEssay, UUID> {

    long countByUserIdAndCreatedAtAfter(UUID userId, OffsetDateTime since);

    long countByCreatedAtAfter(OffsetDateTime since);

    List<ContestEssay> findByUserIdAndQuestionIdOrderByCreatedAtDesc(UUID userId, UUID questionId);

    List<ContestEssay> findByUserIdOrderByCreatedAtAsc(UUID userId);

    List<ContestEssay> findByUserIdAndQuestionIdIn(UUID userId, Collection<UUID> questionIds);

    @Query("select count(e), coalesce(sum(e.score), 0), coalesce(sum(e.maxPoints), 0) from ContestEssay e "
            + "where e.userId = :userId and e.createdAt >= :since")
    List<Object[]> totals(UUID userId, OffsetDateTime since);
}
