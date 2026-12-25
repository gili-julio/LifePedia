package com.lifepedia.api.notification.digest;

import java.util.Map;
import java.util.UUID;

/**
 * Fonte de conteúdo do resumo diário ({@link DailyDigestService}): {@link HeldNotificationsSource} (avisos marcados
 * "Só no resumo") e as partes calculadas na hora ({@link SectionSource}: agenda, hábitos, contas, entregas, Escola,
 * veículos). Fonte nova = outro bean desta interface, sem mudar o job nem a marca contra duplicar. Quem está na hora vem
 * antes, de {@link DigestDueQueries}; a fonte só recebe essas pessoas. Tudo roda na mesma
 * transação do resumo e sempre em lote (nada de consulta por pessoa).
 */
public interface DigestSource {

    /** O que cada pessoa tem no período dela, em lote; quem não tem nada fica fora do mapa. */
    Map<UUID, DigestPart> collect(Map<UUID, DigestRecipient> recipients);

    /** Liga ao resumo criado o que entrou nele. @param digestByUser id do resumo de cada pessoa */
    void attach(Map<UUID, UUID> digestByUser, Map<UUID, DigestPart> parts);
}
