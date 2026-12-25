package com.lifepedia.api.notification.digest;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lifepedia.api.user.AppModule;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.UUID;

/**
 * Um item de uma parte do resumo, calculado na hora (nada é gravado). O front monta o link por {@code kind}.
 *
 * @param refId    id do item (tarefa, evento, compromisso, fixo, entrega, avaliação, documento ou revisão)
 * @param parentId grupo da tarefa, matéria da avaliação ou da aula, veículo do documento/revisão (nulo nos outros)
 * @param time     horário no fuso da pessoa (nulo = sem horário ou dia inteiro)
 * @param amount   valor (só fixos e documentos de veículo; nunca vai para o push nem para o texto do aviso)
 * @param detail   complemento sem dado sensível (situação da entrega, tipo da avaliação, nome do veículo)
 */
public record DigestItem(DigestSection section, AppModule module, Kind kind, UUID refId, UUID parentId, String title,
                         LocalDate date, @JsonFormat(pattern = "HH:mm") LocalTime time, BigDecimal amount, String detail) {

    /** Ordem na tela: dia, horário (sem horário por último), título. */
    public static final Comparator<DigestItem> ORDER = Comparator.comparing(DigestItem::date)
            .thenComparing(DigestItem::time, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(DigestItem::title, String.CASE_INSENSITIVE_ORDER);

    /** O que é o item (define o link e o ícone no front). */
    public enum Kind {
        TASK,
        HABIT,
        EVENT,
        COMMITMENT,
        CLASS,
        BILL,
        DELIVERY,
        ASSESSMENT,
        VEHICLE_DOCUMENT,
        VEHICLE_REVISION
    }
}
