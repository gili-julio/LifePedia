package com.lifepedia.api.notification;

import com.lifepedia.api.user.AppModule;

/** Tipos de notificação com o módulo de cada um. Um tipo novo precisa do texto correspondente no front (features/notifications). */
public enum NotificationType {
    /** data: actorName, actorUsername, groupName, inviteId */
    GROUP_INVITE(AppModule.GROUPS),
    /** data: actorName, actorUsername, groupName, promoted ("true" para quem virou admin) */
    MEMBER_ACCOUNT_DELETED(AppModule.GROUPS),
    /** data: actorName, actorUsername, groupName, taskId, taskTitle, date (se houver) */
    TASK_ASSIGNED(AppModule.TASKS),
    /** Vez no rodízio. data: actorName, actorUsername, groupName, taskId, taskTitle, date */
    TASK_TURN(AppModule.TASKS),
    /** Alguém concluiu uma tarefa da pessoa. data: actorName, actorUsername, groupName, taskId, taskTitle, date */
    TASK_COMPLETED(AppModule.TASKS),
    /** data: actorName, actorUsername, groupName, taskId, taskTitle, preview */
    TASK_COMMENT(AppModule.TASKS),
    /** Ocorrência que ficou atrasada (aviso diário). data: groupName, taskId, taskTitle, date */
    TASK_OVERDUE(AppModule.TASKS),
    /** Lembrete (pessoal ou de grupo). data: taskId, taskTitle, date (dia mostrado), time, minutes, groupName (grupo) */
    TASK_REMINDER(AppModule.TASKS),
    /** data: actorName, actorUsername, requestId */
    FRIEND_REQUEST(AppModule.FRIENDS),
    /** Pedido aceito. data: actorName, actorUsername */
    FRIEND_ACCEPTED(AppModule.FRIENDS),
    /** Parcela de financiamento perto do vencimento. data: financingId, financingName, amount (parte da pessoa), date, groupName (grupo) */
    FINANCING_DUE(AppModule.FINANCING),
    /** Gasto do bem perto do vencimento. data: financingId, financingName, costName, amount, date, groupName (grupo) */
    FINANCING_COST_DUE(AppModule.FINANCING),
    /** Leitura dos documentos pronta para revisar. data: draftId, items */
    IMPORT_READY(AppModule.FINANCE),
    /** Leitura dos documentos falhou. data: draftId */
    IMPORT_FAILED(AppModule.FINANCE),
    /** Mensagem da administração para todos (ou só admins). data: title, body */
    SYSTEM_MESSAGE(Lock.ADMIN),
    /** Projeto de arquitetura compartilhado. data: actorName, actorUsername, projectId, projectName, role, groupName (grupo) */
    ARCHITECTURE_SHARED(AppModule.ARCHITECTURE),
    /** Comentário na maquete. data: actorName, actorUsername, projectId, projectName, preview */
    ARCHITECTURE_COMMENT(AppModule.ARCHITECTURE),
    /** O serviço recusou o token da conta externa. data: provider, nickname, accountId */
    INTEGRATION_FAILED(Lock.ACCOUNT),
    /** Token pessoal perto de vencer. data: provider, nickname, accountId, date */
    INTEGRATION_EXPIRING(Lock.ACCOUNT),
    /** Pipeline falhou (MR da pessoa ou branch principal). data: projectId, projectName, repoName, title, number (MR), branch */
    DEV_PIPELINE_FAILED(AppModule.DEV),
    /** MR da pessoa aprovado. data: projectId, projectName, repoName, title, number */
    DEV_MR_APPROVED(AppModule.DEV),
    /** MR da pessoa aceito. data: projectId, projectName, repoName, title, number, lane (etiqueta aplicada, se houver) */
    DEV_MR_MERGED(AppModule.DEV),
    /** Comentários novos no MR da pessoa. data: projectId, projectName, repoName, title, number, count */
    DEV_MR_COMMENTED(AppModule.DEV),
    /** Pediram a revisão da pessoa. data: projectId, projectName, repoName, title, number, author */
    DEV_REVIEW_REQUESTED(AppModule.DEV),
    /** Issue da pessoa parada numa raia além do limite de dias. data: projectId, projectName, repoName, title, number, lane, days */
    DEV_ISSUE_STUCK(AppModule.DEV),
    /** Matéria em risco. data: courseId, name, reason (GRADE = média parcial baixa, ABSENCES = faltas perto do limite), value */
    SCHOOL_RISK(AppModule.SCHOOL),
    /**
     * Novidade numa entrega (dono e membros do grupo dela). data: deliveryId, name, status (OUT_FOR_DELIVERY, PICKUP,
     * DELIVERED, FAILED, EXCEPTION, EXPIRED, TAX = aguardando pagamento, STALLED = parada), text (último evento), days
     */
    DELIVERY_UPDATE(AppModule.DELIVERIES),
    /** Veículo compartilhado. data: actorName, actorUsername, vehicleId, vehicleName, role, groupName (grupo) */
    VEHICLE_SHARED(AppModule.VEHICLES),
    /**
     * Item de manutenção, revisão ou documento perto de vencer ou vencido (dono e quem lança). data: vehicleId,
     * vehicleName, kind (ITEM, REVISION, DOCUMENT), name, stage (SOON, DUE), date (data esperada), kmLeft
     */
    VEHICLE_REMINDER(AppModule.VEHICLES),
    /**
     * Fatura do cartão: fechando em até 3 dias (CLOSING), fechada vencendo em até 3 dias (DUE) ou meta da fatura em 80% e
     * 100% (BUDGET). data: cardId, cardName, kind, amount, date (fechamento ou vencimento), percent (só BUDGET)
     */
    CARD_REMINDER(AppModule.FINANCE),
    /**
     * Item acompanhado chegou ao preço-alvo (TARGET) ou caiu bastante (DROP); dono e, se marcado, membros do grupo.
     * data: watchId, name, kind, amount (menor preço), previous (preço anterior), store, percent (queda)
     */
    PRICE_ALERT(AppModule.PRICES),
    /**
     * Resumo do dia: avisos marcados "Só no resumo" + partes do dia (agenda, hábitos, contas...). data: count, modules
     * (AppModule separados por vírgula), day, notices (avisos guardados), parts ("TASKS:3,BILLS:2"; só contagens)
     */
    DAILY_DIGEST(Lock.SYSTEM),
    /** Resumo da semana. data: count (itens da semana que vem), modules, day (1º dia da semana), parts, done (tarefas feitas) */
    WEEKLY_DIGEST(Lock.SYSTEM);

    /** Por que o tipo não pode ser desligado nem ir para o resumo. */
    public enum Lock {
        /** Segurança e contas externas. */
        ACCOUNT,
        /** Avisos da administração. */
        ADMIN,
        /** Do próprio sistema de avisos (não aparece nas preferências). */
        SYSTEM
    }

    private final AppModule module;
    private final Lock lock;

    NotificationType(AppModule module) {
        this.module = module;
        this.lock = null;
    }

    NotificationType(Lock lock) {
        this.module = null;
        this.lock = lock;
    }

    /** Módulo do aviso (escondido no perfil = não gera aviso); nulo nos travados. */
    public AppModule module() {
        return module;
    }

    /** Nulo = a pessoa escolhe "Na hora", "Só no resumo diário" ou "Desligado". */
    public Lock lock() {
        return lock;
    }

    public boolean locked() {
        return lock != null;
    }

    /** Aviso de resumo (do dia ou da semana). */
    public boolean digest() {
        return this == DAILY_DIGEST || this == WEEKLY_DIGEST;
    }
}
