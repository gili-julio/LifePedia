package com.lifepedia.api.notification.digest;

import com.lifepedia.api.user.AppModule;

import java.util.EnumSet;
import java.util.Set;

/** Partes do resumo do dia que a pessoa pode tirar (preferência "o que entra no resumo"). */
public enum DigestSection {
    /** Tarefas do dia (no da semana: as que têm horário). */
    TASKS(EnumSet.of(AppModule.TASKS)),
    /** Hábitos do dia (só no resumo do dia). */
    HABITS(EnumSet.of(AppModule.TASKS)),
    /** Eventos da agenda conectada e compromissos da Frequência. */
    EVENTS(EnumSet.of(AppModule.AGENDA, AppModule.ATTENDANCE)),
    /** Fixos de despesa que vencem (hoje e nos próximos 3 dias; na semana, nos 7 dias). */
    BILLS(EnumSet.of(AppModule.FINANCE)),
    /** Entregas com previsão no período ou com movimento novo. */
    DELIVERIES(EnumSet.of(AppModule.DELIVERIES)),
    /** Aulas, provas e entregas da Escola. */
    SCHOOL(EnumSet.of(AppModule.SCHOOL)),
    /** Documentos e revisões de veículo com data. */
    VEHICLES(EnumSet.of(AppModule.VEHICLES));

    private final Set<AppModule> modules;

    DigestSection(Set<AppModule> modules) {
        this.modules = modules;
    }

    /** Módulos de onde vêm os itens (todos escondidos = a parte some das preferências). */
    public Set<AppModule> modules() {
        return modules;
    }
}
