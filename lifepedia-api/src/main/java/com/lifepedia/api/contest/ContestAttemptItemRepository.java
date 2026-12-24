package com.lifepedia.api.contest;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContestAttemptItemRepository extends JpaRepository<ContestAttemptItem, UUID> {

    List<ContestAttemptItem> findByAttemptIdOrderByPositionAsc(UUID attemptId);

    List<ContestAttemptItem> findByAttemptIdIn(Collection<UUID> attemptIds);

    Optional<ContestAttemptItem> findByIdAndAttemptId(UUID id, UUID attemptId);
}
