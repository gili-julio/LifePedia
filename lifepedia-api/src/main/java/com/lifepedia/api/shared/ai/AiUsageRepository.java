package com.lifepedia.api.shared.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface AiUsageRepository extends JpaRepository<AiUsage, UUID> {

    long countByCreatedAtAfter(OffsetDateTime since);

    long countByUserIdAndFeatureAndCreatedAtAfter(UUID userId, String feature, OffsetDateTime since);
}
