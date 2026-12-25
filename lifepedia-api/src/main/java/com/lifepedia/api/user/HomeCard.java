package com.lifepedia.api.user;

/**
 * Cartões do Início, na ordem padrão. Quem já mudou a ordem recebe o cartão novo no fim, na ordem daqui.
 * O cartão de um módulo escondido no perfil some sozinho, sem mexer no layout ({@link #module()} nulo = não depende de
 * módulo).
 */
public enum HomeCard {
    DAY_DIGEST(null),
    TASKS(AppModule.TASKS),
    HABITS(AppModule.TASKS),
    ATTENDANCE(AppModule.ATTENDANCE),
    SCHOOL(AppModule.SCHOOL),
    CONTESTS(AppModule.SCHOOL),
    FINANCE(AppModule.FINANCE),
    FINANCING(AppModule.FINANCING),
    NOTES(AppModule.NOTES),
    DEV(AppModule.DEV),
    DELIVERIES(AppModule.DELIVERIES),
    VEHICLES(AppModule.VEHICLES),
    PRICES(AppModule.PRICES),
    ARCHITECTURE(AppModule.ARCHITECTURE),
    ACCOUNTS(null);

    private final AppModule module;

    HomeCard(AppModule module) {
        this.module = module;
    }

    public AppModule module() {
        return module;
    }
}
