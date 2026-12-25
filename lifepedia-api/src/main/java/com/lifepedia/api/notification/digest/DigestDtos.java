package com.lifepedia.api.notification.digest;

import com.lifepedia.api.notification.NotificationService.DigestGroup;
import com.lifepedia.api.notification.digest.WeekRecapQueries.WeekRecap;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class DigestDtos {

    /** Itens mostrados por parte (o total vem em {@code total}). */
    public static final int MAX_ITEMS = 30;

    private DigestDtos() {
    }

    /** Resumo do dia ou da semana. */
    public enum Kind {
        DAY,
        WEEK
    }

    /**
     * Resumo aberto: o aviso (se houver) com os avisos guardados e as partes calculadas na hora para o período.
     *
     * @param id       aviso do resumo (nulo em "hoje" e "esta semana", que não geram aviso)
     * @param from     dia do resumo (na semana, o 1º dia da semana que vem)
     * @param to       último dia (igual a {@code from} no do dia)
     * @param count    avisos guardados que entraram no resumo
     * @param groups   esses avisos por módulo
     * @param sections partes do período, na ordem do enum (só as ligadas e com módulo visível)
     * @param recap    semana que passou (só no da semana)
     * @param pending  avisos guardados esperando o próximo resumo (só em "hoje")
     * @param homeCard a pessoa quer o "Seu dia" no Início
     */
    public record DigestResponse(UUID id, Kind kind, LocalDate from, LocalDate to, OffsetDateTime createdAt, boolean read,
                                 int count, List<DigestGroup> groups, List<SectionView> sections, WeekRecap recap,
                                 long pending, boolean homeCard) {
    }

    /** @param total itens da parte (a lista vai até {@link #MAX_ITEMS}) */
    public record SectionView(DigestSection section, int total, List<DigestItem> items) {
    }
}
