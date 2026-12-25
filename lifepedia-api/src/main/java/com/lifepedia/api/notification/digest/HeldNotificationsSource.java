package com.lifepedia.api.notification.digest;

import com.lifepedia.api.notification.Notification;
import com.lifepedia.api.notification.NotificationRepository;
import com.lifepedia.api.user.AppModule;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Avisos guardados para o resumo ("Só no resumo diário") que ainda não entraram em nenhum. */
@Component
public class HeldNotificationsSource implements DigestSource {

    private final NotificationRepository notifications;

    public HeldNotificationsSource(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Override
    public Map<UUID, DigestPart> collect(Map<UUID, DigestRecipient> recipients) {
        if (recipients.isEmpty()) return Map.of();
        Map<UUID, List<Notification>> byUser = notifications.findPendingDigest(recipients.keySet()).stream()
                .collect(Collectors.groupingBy(Notification::getUserId));
        Map<UUID, DigestPart> parts = new HashMap<>();
        byUser.forEach((userId, items) -> {
            Set<AppModule> modules = EnumSet.noneOf(AppModule.class);
            items.stream().map(n -> n.getType().module()).filter(m -> m != null).forEach(modules::add);
            parts.put(userId, new DigestPart(items.size(), modules, items.stream().map(Notification::getId).toList(), Map.of()));
        });
        return parts;
    }

    @Override
    public void attach(Map<UUID, UUID> digestByUser, Map<UUID, DigestPart> parts) {
        List<UUID> ids = parts.entrySet().stream().filter(e -> digestByUser.containsKey(e.getKey()))
                .flatMap(e -> e.getValue().ids().stream()).toList();
        if (!ids.isEmpty()) notifications.attachToDigests(digestByUser.values(), ids);
    }
}
