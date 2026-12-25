package com.lifepedia.api.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** "Visível" = no sino: fora do resumo e já fora do silêncio em que foi criada. */
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    String VISIBLE = "n.inDigest = false and (n.heldUntil is null or n.heldUntil <= :now)";

    @Query("select n from Notification n where n.userId = :userId and " + VISIBLE + " order by n.createdAt desc")
    Page<Notification> findVisible(UUID userId, OffsetDateTime now, Pageable pageable);

    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

    @Query("select count(n) from Notification n where n.userId = :userId and n.readAt is null and " + VISIBLE)
    long countVisibleUnread(UUID userId, OffsetDateTime now);

    /** Avisos ainda guardados pelo silêncio passam a esperar até {@code until} ({@code now} = aparecem no sino já). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "update notifications set held_until = :until where user_id = :userId and held_until > :now", nativeQuery = true)
    int rehold(UUID userId, OffsetDateTime now, OffsetDateTime until);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Notification n set n.readAt = :now where n.userId = :userId and n.readAt is null and " + VISIBLE)
    int markAllRead(UUID userId, OffsetDateTime now);

    @Query("select n from Notification n where n.userId in :userIds and n.inDigest = true and n.digestId is null")
    List<Notification> findPendingDigest(Collection<UUID> userIds);

    @Query("select count(n) from Notification n where n.userId = :userId and n.inDigest = true and n.digestId is null")
    long countPendingDigest(UUID userId);

    List<Notification> findByDigestIdAndUserIdOrderByCreatedAtDesc(UUID digestId, UUID userId);

    /** Liga cada aviso guardado ao resumo da mesma pessoa (os resumos são de pessoas diferentes). */
    @Modifying(flushAutomatically = true)
    @Query(nativeQuery = true, value = """
            update notifications n set digest_id = d.id from notifications d
            where d.id in (:digestIds) and d.type = 'DAILY_DIGEST' and d.user_id = n.user_id
              and n.id in (:ids) and n.in_digest and n.digest_id is null""")
    int attachToDigests(Collection<UUID> digestIds, Collection<UUID> ids);
}
