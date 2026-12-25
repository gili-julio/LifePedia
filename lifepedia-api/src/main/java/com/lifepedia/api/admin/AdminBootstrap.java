package com.lifepedia.api.admin;

import com.lifepedia.api.admin.AuditEntry.Action;
import com.lifepedia.api.auth.GoogleEmailVerifiedEvent;
import com.lifepedia.api.config.AdminProperties;
import com.lifepedia.api.user.UserRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * A conta do {@code ADMIN_EMAIL} vira admin só com o e-mail comprovado: login ou vínculo com Google que confirmou o e-mail
 * ({@code email_verified}). Cadastro por senha com esse e-mail nasce comum (o app não confirma e-mail); quem já é admin
 * continua.
 */
@Component
public class AdminBootstrap {

    private final AdminProperties properties;
    private final UserRepository users;
    private final AuditService audit;

    public AdminBootstrap(AdminProperties properties, UserRepository users, AuditService audit) {
        this.properties = properties;
        this.users = users;
        this.audit = audit;
    }

    /** Mesma transação do login/vínculo, então a resposta já vem com {@code admin}. */
    @EventListener
    public void onGoogleEmailVerified(GoogleEmailVerifiedEvent event) {
        users.findById(event.userId()).filter(user -> properties.isFixed(user.getEmail()) && !user.isAdmin()).ifPresent(user -> {
            user.setAdmin(true);
            audit.record(null, Action.ADMIN_FIXED, user, null);
        });
    }
}
