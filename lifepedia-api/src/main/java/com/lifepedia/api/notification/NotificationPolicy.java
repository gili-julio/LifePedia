package com.lifepedia.api.notification;

import com.lifepedia.api.config.TimeProperties;
import com.lifepedia.api.user.AppModule;
import com.lifepedia.api.user.User;
import com.lifepedia.api.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Decide, em lote, como um aviso chega a cada pessoa: módulo escondido ou tipo desligado não gera aviso; "Só no resumo"
 * guarda para o resumo diário; no horário de silêncio fica guardado (sem push) até o fim dele. Tipos travados
 * ({@link NotificationType#locked()}) sempre chegam, respeitando só o silêncio.
 */
@Component
public class NotificationPolicy {

    /** Como o aviso é entregue. */
    public enum Delivery {
        /** Sino e push agora. */
        NOW,
        /** Sino só no fim do silêncio, sem push. */
        HELD,
        /** Só no próximo resumo diário. */
        DIGEST,
        /** Não gera aviso. */
        SKIP
    }

    /** @param heldUntil fim do silêncio (só em {@link Delivery#HELD}) */
    public record Route(Delivery delivery, Instant heldUntil) {
    }

    private static final Logger log = LoggerFactory.getLogger(NotificationPolicy.class);

    private final NotificationSettingsRepository settings;
    private final UserRepository users;
    private final TimeProperties time;

    public NotificationPolicy(NotificationSettingsRepository settings, UserRepository users, TimeProperties time) {
        this.settings = settings;
        this.users = users;
        this.time = time;
    }

    /** Rota de cada pessoa para um aviso do tipo {@code type} criado em {@code now}. */
    public Map<UUID, Route> route(Collection<UUID> userIds, NotificationType type, Instant now) {
        Map<UUID, NotificationSettings> byUser = load(userIds);
        Set<UUID> hidden = hiding(userIds, type.module());
        Map<UUID, Route> routes = new HashMap<>();
        for (UUID id : userIds) {
            NotificationSettings s = byUser.get(id);
            NotificationMode mode = type.locked() || s == null ? NotificationMode.IMMEDIATE : s.mode(type);
            if (hidden.contains(id) || mode == NotificationMode.OFF) {
                routes.put(id, new Route(Delivery.SKIP, null));
            } else if (mode == NotificationMode.DIGEST) {
                routes.put(id, new Route(Delivery.DIGEST, null));
            } else {
                Instant until = quietUntil(s, now);
                routes.put(id, until == null ? new Route(Delivery.NOW, null) : new Route(Delivery.HELD, until));
            }
        }
        return routes;
    }

    /** Quem recebe push agora de algo do módulo (chat dos grupos): módulo visível e fora do silêncio. */
    public List<UUID> pushable(Collection<UUID> userIds, AppModule module, Instant now) {
        if (userIds.isEmpty()) return List.of();
        Map<UUID, NotificationSettings> byUser = load(userIds);
        Set<UUID> hidden = hiding(userIds, module);
        return userIds.stream().filter(id -> !hidden.contains(id) && quietUntil(byUser.get(id), now) == null).toList();
    }

    /** Fuso da pessoa (o do app quando ela não escolheu ou quando o gravado deixou de existir). */
    public ZoneId zone(NotificationSettings s) {
        return zone(s == null ? null : s.getTimeZone());
    }

    /** Fuso gravado (texto) que vale: nulo ou inexistente = o do app. */
    public ZoneId zone(String timeZone) {
        if (timeZone == null) return time.zone();
        try {
            return ZoneId.of(timeZone);
        } catch (DateTimeException e) {
            log.warn("Fuso gravado nas preferências de notificação não existe mais; usando o fuso do app.");
            return time.zone();
        }
    }

    /** Fim do silêncio se {@code now} cai nele; nulo fora ou com o silêncio desligado. */
    public Instant quietUntil(NotificationSettings s, Instant now) {
        if (s == null || !s.isQuietEnabled()) return null;
        return NotificationTimes.quietUntil(s.getQuietStart(), s.getQuietEnd(), zone(s), now);
    }

    private Map<UUID, NotificationSettings> load(Collection<UUID> userIds) {
        return settings.findAllById(userIds).stream()
                .collect(Collectors.toMap(NotificationSettings::getUserId, Function.identity()));
    }

    private Set<UUID> hiding(Collection<UUID> userIds, AppModule module) {
        if (module == null) return Set.of();
        return users.findAllById(userIds).stream().filter(u -> u.hiddenModules().contains(module))
                .map(User::getId).collect(Collectors.toSet());
    }
}
