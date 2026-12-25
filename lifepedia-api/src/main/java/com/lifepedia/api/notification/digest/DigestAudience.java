package com.lifepedia.api.notification.digest;

import com.lifepedia.api.notification.NotificationPolicy;
import com.lifepedia.api.notification.NotificationSettings;
import com.lifepedia.api.notification.NotificationSettingsRepository;
import com.lifepedia.api.user.AppModule;
import com.lifepedia.api.user.HomeCard;
import com.lifepedia.api.user.User;
import com.lifepedia.api.user.UserRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Carrega, em lote (duas consultas), o que vale para o resumo de cada pessoa: fuso, módulos escondidos e preferências. */
@Component
public class DigestAudience {

    private final NotificationSettingsRepository settings;
    private final UserRepository users;
    private final NotificationPolicy policy;

    public DigestAudience(NotificationSettingsRepository settings, UserRepository users, NotificationPolicy policy) {
        this.settings = settings;
        this.users = users;
        this.policy = policy;
    }

    /**
     * Preferências de uma pessoa para o resumo.
     *
     * @param settings nulo = padrão
     * @param homeCard cartão "Seu dia" visível no layout do Início
     */
    public record Person(UUID userId, NotificationSettings settings, ZoneId zone, Set<AppModule> hidden, boolean homeCard) {

        /** Partes desligadas do resumo do dia. */
        public Set<DigestSection> off() {
            return settings == null ? Set.of() : settings.digestOff();
        }

        /** Quem recebe o resumo do dia de {@code day} (com as partes que a pessoa tirou). */
        public DigestRecipient day(LocalDate day) {
            return new DigestRecipient(userId, new DigestWindow(day, zone, false), hidden, off());
        }

        /** Quem recebe o resumo da semana que começa em {@code from} (as partes do dia não valem aqui). */
        public DigestRecipient week(LocalDate from) {
            return new DigestRecipient(userId, new DigestWindow(from, zone, true), hidden, Set.of());
        }
    }

    public Map<UUID, Person> load(Collection<UUID> userIds) {
        if (userIds.isEmpty()) return Map.of();
        Map<UUID, NotificationSettings> byUser = settings.findAllById(userIds).stream()
                .collect(Collectors.toMap(NotificationSettings::getUserId, Function.identity()));
        Map<UUID, Person> result = new HashMap<>();
        for (User user : users.findAllById(userIds)) {
            NotificationSettings s = byUser.get(user.getId());
            Set<AppModule> hidden = EnumSet.noneOf(AppModule.class);
            hidden.addAll(user.hiddenModules());
            result.put(user.getId(), new Person(user.getId(), s, policy.zone(s), hidden,
                    user.isHomeCardVisible(HomeCard.DAY_DIGEST)));
        }
        return result;
    }
}
