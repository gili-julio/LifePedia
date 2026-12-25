package com.lifepedia.api.notification.digest;

import com.lifepedia.api.user.AppModule;

import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Dados gravados no aviso do resumo (só contagens, nunca valores nem nomes): {@code count} (total), {@code modules}
 * ({@code AppModule} separados por vírgula), {@code day} (dia do resumo; na semana, o 1º dia da semana que vem),
 * {@code notices} (avisos guardados) e {@code parts} ("TASKS:3,BILLS:2"); na semana também {@code done} (tarefas
 * concluídas na semana que passou).
 */
final class DigestData {

    private DigestData() {
    }

    /** Resumo do dia a partir das partes das fontes; nulo sem nada. */
    static Map<String, String> of(Collection<DigestPart> parts, LocalDate day) {
        int count = 0;
        int notices = 0;
        Set<AppModule> modules = EnumSet.noneOf(AppModule.class);
        Map<DigestSection, Integer> sections = new EnumMap<>(DigestSection.class);
        for (DigestPart part : parts) {
            count += part.count();
            modules.addAll(part.modules());
            if (part.sections().isEmpty()) notices += part.count();
            part.sections().forEach((section, n) -> sections.merge(section, n, Integer::sum));
        }
        if (count == 0) return null;
        Map<String, String> data = base(count, modules, day, sections);
        data.put("notices", String.valueOf(notices));
        return data;
    }

    /** Resumo da semana; nulo sem nada na semana que vem nem tarefa concluída na que passou. */
    static Map<String, String> week(Map<DigestSection, Integer> ahead, Set<AppModule> modules, long done, LocalDate from) {
        int count = ahead.values().stream().mapToInt(Integer::intValue).sum();
        if (count == 0 && done == 0) return null;
        Map<String, String> data = base(count, modules, from, ahead);
        data.put("done", String.valueOf(done));
        return data;
    }

    private static Map<String, String> base(int count, Set<AppModule> modules, LocalDate day, Map<DigestSection, Integer> sections) {
        Map<String, String> data = new HashMap<>();
        data.put("count", String.valueOf(count));
        data.put("modules", modules.stream().map(Enum::name).collect(Collectors.joining(",")));
        data.put("day", day.toString());
        data.put("parts", sections.entrySet().stream().map(e -> e.getKey().name() + ":" + e.getValue())
                .collect(Collectors.joining(",")));
        return data;
    }
}
