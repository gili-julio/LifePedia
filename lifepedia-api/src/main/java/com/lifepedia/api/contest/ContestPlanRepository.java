package com.lifepedia.api.contest;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ContestPlanRepository extends JpaRepository<ContestPlan, UUID> {

    Optional<ContestPlan> findByUserId(UUID userId);
}
