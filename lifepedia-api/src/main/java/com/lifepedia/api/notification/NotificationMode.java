package com.lifepedia.api.notification;

/** Como um tipo de aviso chega para a pessoa. */
public enum NotificationMode {
    /** Na hora (padrão): sino e push, respeitando o horário de silêncio. */
    IMMEDIATE,
    /** Só no resumo diário: guardado e entregue junto no horário do resumo. */
    DIGEST,
    /** Desligado: o aviso não é criado. */
    OFF
}
