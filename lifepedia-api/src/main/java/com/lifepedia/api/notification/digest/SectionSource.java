package com.lifepedia.api.notification.digest;

import com.lifepedia.api.user.AppModule;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Parte do resumo calculada na hora a partir dos dados do módulo (nada é gravado nem ligado ao resumo): o mesmo
 * {@link #items} serve ao job (em lote), à tela do resumo e ao "Seu dia" do Início. Só lê dados da própria pessoa
 * (dono, responsável ou com acesso pelo módulo) e respeita módulo escondido e parte desligada.
 */
public abstract class SectionSource implements DigestSource {

    /** Partes que esta fonte preenche. */
    public abstract Set<DigestSection> sections();

    /** Itens de cada pessoa no período dela, em lote e ainda sem os filtros da pessoa. */
    protected abstract Map<UUID, List<DigestItem>> load(Collection<DigestRecipient> recipients);

    /** Itens de cada pessoa já filtrados (parte ligada, módulo visível), na ordem da tela; sem nada = fora do mapa. */
    public Map<UUID, List<DigestItem>> items(Collection<DigestRecipient> recipients) {
        List<DigestRecipient> wanted = recipients.stream().filter(r -> sections().stream().anyMatch(r::wants)).toList();
        if (wanted.isEmpty()) return Map.of();
        Map<UUID, DigestRecipient> byUser = new HashMap<>();
        wanted.forEach(r -> byUser.put(r.userId(), r));
        Map<UUID, List<DigestItem>> result = new HashMap<>();
        load(wanted).forEach((userId, items) -> {
            DigestRecipient recipient = byUser.get(userId);
            if (recipient == null) return;
            List<DigestItem> kept = new ArrayList<>(items.stream().filter(recipient::accepts).toList());
            kept.sort(DigestItem.ORDER);
            if (!kept.isEmpty()) result.put(userId, kept);
        });
        return result;
    }

    @Override
    public Map<UUID, DigestPart> collect(Map<UUID, DigestRecipient> recipients) {
        Map<UUID, DigestPart> parts = new HashMap<>();
        items(recipients.values()).forEach((userId, items) -> {
            Set<AppModule> modules = EnumSet.noneOf(AppModule.class);
            Map<DigestSection, Integer> counts = new EnumMap<>(DigestSection.class);
            for (DigestItem item : items) {
                modules.add(item.module());
                counts.merge(item.section(), 1, Integer::sum);
            }
            parts.put(userId, new DigestPart(items.size(), modules, List.of(), counts));
        });
        return parts;
    }

    /** Nada a ligar: as partes calculadas são refeitas ao abrir o resumo. */
    @Override
    public void attach(Map<UUID, UUID> digestByUser, Map<UUID, DigestPart> parts) {
    }

    /** Menor primeiro dia entre os períodos. */
    protected static LocalDate minFrom(Collection<DigestRecipient> recipients) {
        return recipients.stream().map(r -> r.window().from()).min(LocalDate::compareTo).orElseThrow();
    }

    /** Maior último dia (de vencimento) entre os períodos. */
    protected static LocalDate maxDueTo(Collection<DigestRecipient> recipients) {
        return recipients.stream().map(r -> r.window().dueTo()).max(LocalDate::compareTo).orElseThrow();
    }

    /** Maior último dia entre os períodos. */
    protected static LocalDate maxTo(Collection<DigestRecipient> recipients) {
        return recipients.stream().map(r -> r.window().to()).max(LocalDate::compareTo).orElseThrow();
    }

    protected static List<UUID> ids(Collection<DigestRecipient> recipients) {
        return recipients.stream().map(DigestRecipient::userId).toList();
    }

    /**
     * Junta as linhas por pessoa, só as que caem no período dela.
     *
     * @param due usa o período de vencimentos ({@link DigestWindow#dueTo}) em vez do dia/semana
     */
    protected static Map<UUID, List<DigestItem>> group(List<Row> rows, Collection<DigestRecipient> recipients, boolean due) {
        Map<UUID, DigestWindow> windows = new HashMap<>();
        recipients.forEach(r -> windows.put(r.userId(), r.window()));
        Map<UUID, List<DigestItem>> result = new HashMap<>();
        for (Row row : rows) {
            DigestWindow window = windows.get(row.userId());
            if (window == null) continue;
            LocalDate day = row.item().date();
            if (due ? !window.includesDue(day) : !window.includes(day)) continue;
            result.computeIfAbsent(row.userId(), k -> new ArrayList<>()).add(row.item());
        }
        return result;
    }

    /** Item de uma pessoa (a mesma entrega ou veículo pode aparecer para várias). */
    public record Row(UUID userId, DigestItem item) {
    }
}
