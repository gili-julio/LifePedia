package com.lifepedia.api.contest;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ContestAnswerRepository extends JpaRepository<ContestAnswer, UUID> {

    boolean existsByUserIdAndQuestionId(UUID userId, UUID questionId);

    /** Respostas da pessoa a estas questões, da mais nova para a mais antiga. */
    @Query("select a from ContestAnswer a where a.userId = :userId and a.questionId in :ids order by a.createdAt desc, a.id")
    List<ContestAnswer> latest(UUID userId, Collection<UUID> ids);

    @Query("select a.answer, count(a) from ContestAnswer a where a.questionId = :questionId group by a.answer")
    List<Object[]> distribution(UUID questionId);

    List<ContestAnswer> findByUserIdOrderByCreatedAtAsc(UUID userId);
}
