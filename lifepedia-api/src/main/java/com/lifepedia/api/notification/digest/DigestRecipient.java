package com.lifepedia.api.notification.digest;

import com.lifepedia.api.user.AppModule;

import java.util.Set;
import java.util.UUID;

/**
 * Quem recebe um resumo, com o período e o que fica de fora: módulos escondidos no perfil e partes desligadas nas
 * preferências.
 */
public record DigestRecipient(UUID userId, DigestWindow window, Set<AppModule> hidden, Set<DigestSection> off) {

    /** A parte está ligada e tem algum módulo visível. */
    public boolean wants(DigestSection section) {
        return !off.contains(section) && section.modules().stream().anyMatch(m -> !hidden.contains(m));
    }

    public boolean accepts(DigestItem item) {
        return !off.contains(item.section()) && !hidden.contains(item.module());
    }
}
