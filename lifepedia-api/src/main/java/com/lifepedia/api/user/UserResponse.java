package com.lifepedia.api.user;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * @param imageUrl        nulo sem foto
 * @param profileComplete false = falta dado obrigatório (ex.: username); o front leva ao perfil
 * @param googleLinked    conta Google vinculada
 * @param hasPassword     false = conta criada pelo Google, entra só por ele
 * @param admin           acesso ao painel de administração
 * @param preferences     menu só com ícones, módulos escondidos e cartões do Início (valem em todos os aparelhos)
 */
public record UserResponse(UUID id, String name, String username, String email, String imageUrl,
                           OffsetDateTime createdAt, boolean profileComplete, boolean googleLinked, boolean hasPassword,
                           boolean termsAccepted, boolean admin, Preferences preferences) {

    /** @param homeLayout ordem e cartões escondidos do Início (desde o arquivo {@code @16}) */
    public record Preferences(boolean sidebarIcons, List<AppModule> hiddenModules, HomeLayout homeLayout) {

        public static Preferences of(User user) {
            return new Preferences(user.isSidebarIcons(), user.hiddenModules(), user.homeLayout());
        }
    }

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getUsername(), user.getEmail(), user.imageUrl(),
                user.getCreatedAt(), user.isProfileComplete(), user.getGoogleSub() != null, user.hasPassword(),
                user.hasAcceptedTerms(), user.isAdmin(), Preferences.of(user));
    }
}
