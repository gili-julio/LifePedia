package com.lifepedia.api.notification.push;

import com.lifepedia.api.notification.NotificationType;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Texto do push de cada notificação; espelha {@code notification-content.tsx} do front, sem formatação. */
public final class PushTexts {

    private static final String APP = "LifePedia";
    private static final String IMPORT_LINK = "/financeiro/importar";
    private static final String INTEGRATIONS_LINK = "/integracoes";
    /** Partes do resumo no push (até 3; o resto soma em "mais N itens"). */
    private static final int MAX_PARTS = 3;
    /** Nome de cada parte (singular, plural), na ordem do texto; espelha {@code digestParts} no front. */
    private static final String[][] PART_LABELS = {
            {"EVENTS", "compromisso", "compromissos"},
            {"TASKS", "tarefa", "tarefas"},
            {"HABITS", "hábito", "hábitos"},
            {"BILLS", "conta vencendo", "contas vencendo"},
            {"SCHOOL", "item da Escola", "itens da Escola"},
            {"DELIVERIES", "entrega", "entregas"},
            {"VEHICLES", "lembrete de veículo", "lembretes de veículo"},
    };

    private PushTexts() {
    }

    public static PushMessage of(NotificationType type, Map<String, String> data, UUID groupId) {
        String group = data.get("groupName");
        String title = group == null ? APP : group;
        String actor = data.getOrDefault("actorName", "");
        String task = data.getOrDefault("taskTitle", "");
        String tag = type.name() + ":" + data.getOrDefault("taskId", data.getOrDefault("requestId", data.getOrDefault("financingId", "")));
        return switch (type) {
            case TASK_ASSIGNED -> new PushMessage(title, actor + " te deixou responsável por " + task + onDay(data),
                    taskLink(data, groupId), tag, false);
            case TASK_TURN -> new PushMessage(title, "É a sua vez: " + task + onDay(data), taskLink(data, groupId), tag, false);
            case TASK_COMPLETED -> new PushMessage(title, actor + " concluiu " + task + onDay(data),
                    taskLink(data, groupId), tag, false);
            case TASK_COMMENT -> new PushMessage(title, actor + " comentou em " + task + ": “" + data.getOrDefault("preview", "") + "”",
                    taskLink(data, groupId), tag, false);
            case TASK_OVERDUE -> new PushMessage(title, task + onDay(data) + " ficou atrasada", taskLink(data, groupId), tag, false);
            case TASK_REMINDER -> new PushMessage(title, "Lembrete: " + task + " às " + time(data) + onDay(data),
                    taskLink(data, groupId), tag, true);
            case GROUP_INVITE -> new PushMessage(APP, actor + " te chamou para participar do grupo " + group,
                    "/grupos?aba=solicitacoes", tag, false);
            case MEMBER_ACCOUNT_DELETED -> new PushMessage(title, actor + " excluiu a conta e saiu do grupo"
                    + ("true".equals(data.get("promoted")) ? ". Agora você é administrador." : "."),
                    groupId == null ? "/grupos" : "/grupos/" + groupId, tag, false);
            case FRIEND_REQUEST -> new PushMessage(APP, actor + " quer ser seu amigo", "/amigos?aba=pedidos", tag, false);
            case FRIEND_ACCEPTED -> new PushMessage(APP, actor + " aceitou seu pedido de amizade", "/amigos", tag, false);
            case FINANCING_DUE -> new PushMessage(title, "Parcela de " + data.getOrDefault("financingName", "")
                    + " vence" + onDay(data) + ": " + money(data), financingLink(data, groupId), tag, false);
            case FINANCING_COST_DUE -> new PushMessage(title, data.getOrDefault("costName", "") + " de "
                    + data.getOrDefault("financingName", "") + " vence" + onDay(data) + ": " + money(data),
                    financingLink(data, groupId), tag + ":" + data.getOrDefault("costName", ""), false);
            case IMPORT_READY -> new PushMessage(APP, "Importação concluída: " + data.getOrDefault("items", "")
                    + " item(ns) esperam sua revisão", IMPORT_LINK, importTag(type, data), false);
            case IMPORT_FAILED -> new PushMessage(APP, "Não foi possível ler seus documentos", IMPORT_LINK, importTag(type, data), false);
            case SYSTEM_MESSAGE -> new PushMessage(data.getOrDefault("title", APP), data.getOrDefault("body", ""), "/",
                    "system:" + data.getOrDefault("title", ""), false);
            case ARCHITECTURE_SHARED -> new PushMessage(title, actor + " compartilhou o projeto " + project(data)
                    + (group == null ? " com você" : " com o grupo"), projectLink(data), projectTag(type, data), false);
            case ARCHITECTURE_COMMENT -> new PushMessage(APP, actor + " comentou em " + project(data) + ": “"
                    + data.getOrDefault("preview", "") + "”", projectLink(data), projectTag(type, data), false);
            case INTEGRATION_FAILED -> new PushMessage(APP, "A conta " + data.getOrDefault("nickname", "") + " ("
                    + provider(data) + ") parou de sincronizar. Conecte de novo.", INTEGRATIONS_LINK, accountTag(type, data), false);
            case INTEGRATION_EXPIRING -> new PushMessage(APP, "O token de " + data.getOrDefault("nickname", "") + " ("
                    + provider(data) + ") vence" + onDay(data), INTEGRATIONS_LINK, accountTag(type, data), false);
            case DEV_PIPELINE_FAILED -> new PushMessage(devTitle(data), "Pipeline falhou: " + devItem(data), devLink(data),
                    devTag(type, data), false);
            case DEV_MR_APPROVED -> new PushMessage(devTitle(data), "MR aprovado: " + devItem(data), devLink(data),
                    devTag(type, data), false);
            case DEV_MR_MERGED -> new PushMessage(devTitle(data), "MR aceito: " + devItem(data)
                    + (data.containsKey("lane") ? ". Issue movida para " + data.get("lane") : ""), devLink(data),
                    devTag(type, data), false);
            case DEV_MR_COMMENTED -> new PushMessage(devTitle(data), data.getOrDefault("count", "") + " comentário(s) novo(s) em "
                    + devItem(data), devLink(data), devTag(type, data), false);
            case DEV_REVIEW_REQUESTED -> new PushMessage(devTitle(data), data.getOrDefault("author", "") + " pediu sua revisão: "
                    + devItem(data), devLink(data), devTag(type, data), false);
            case DEV_ISSUE_STUCK -> new PushMessage(devTitle(data), "#" + data.getOrDefault("number", "") + " "
                    + data.getOrDefault("title", "") + " está em " + data.getOrDefault("lane", "") + " há " + data.getOrDefault("days", "")
                    + " dias (" + data.getOrDefault("repoName", "") + ")", devLink(data), devTag(type, data), false);
            case SCHOOL_RISK -> new PushMessage(data.getOrDefault("name", APP), "ABSENCES".equals(data.get("reason"))
                    ? "Faltas perto do limite: cabem mais " + data.getOrDefault("value", "") + "."
                    : "Média parcial " + data.getOrDefault("value", "").replace('.', ',') + ", abaixo do necessário para aprovar.",
                    "/escola/materias/" + URLEncoder.encode(data.getOrDefault("courseId", ""), StandardCharsets.UTF_8),
                    type.name() + ":" + data.get("courseId") + ":" + data.getOrDefault("reason", ""), false);
            case DELIVERY_UPDATE -> new PushMessage(data.getOrDefault("name", APP), deliveryText(data),
                    "/entregas/" + URLEncoder.encode(data.getOrDefault("deliveryId", ""), StandardCharsets.UTF_8),
                    type.name() + ":" + data.getOrDefault("deliveryId", ""), "OUT_FOR_DELIVERY".equals(data.get("status")));
            case VEHICLE_SHARED -> new PushMessage(title, actor + " compartilhou o veículo " + data.getOrDefault("vehicleName", "")
                    + (group == null ? " com você" : " com o grupo"), vehicleLink(data), type.name() + ":" + data.get("vehicleId"), false);
            case VEHICLE_REMINDER -> new PushMessage(data.getOrDefault("vehicleName", APP), vehicleText(data), vehicleLink(data),
                    type.name() + ":" + data.get("vehicleId") + ":" + data.getOrDefault("name", ""), false);
            case CARD_REMINDER -> new PushMessage(data.getOrDefault("cardName", APP), cardText(data),
                    "/financeiro/carteira/" + URLEncoder.encode(data.getOrDefault("cardId", ""), StandardCharsets.UTF_8),
                    type.name() + ":" + data.get("cardId") + ":" + data.getOrDefault("kind", ""), false);
            case PRICE_ALERT -> new PushMessage(data.getOrDefault("name", APP), priceText(data),
                    "/precos/" + URLEncoder.encode(data.getOrDefault("watchId", ""), StandardCharsets.UTF_8),
                    type.name() + ":" + data.get("watchId"), false);
            case DAILY_DIGEST -> new PushMessage(APP, digestText(data), "/", "digest", false);
            case WEEKLY_DIGEST -> new PushMessage(APP, weekText(data), "/", "weekly-digest", false);
        };
    }

    /**
     * Resumo do dia ou da semana: abre a tela do resumo; a tag faz o de hoje substituir o de ontem. Só contagens: nunca
     * valores, nomes de pessoas nem títulos.
     */
    public static PushMessage digest(NotificationType type, UUID id, Map<String, String> data) {
        boolean week = type == NotificationType.WEEKLY_DIGEST;
        return new PushMessage(APP, week ? weekText(data) : digestText(data), "/notificacoes/resumo/" + id,
                week ? "weekly-digest" : "digest", false);
    }

    /** Mensagem nova no chat; a tag por grupo faz a última substituir as anteriores. */
    public static PushMessage chat(UUID groupId, String groupName, String author, String body) {
        String text = body.length() > 140 ? body.substring(0, 139) + "…" : body;
        return new PushMessage(groupName, author + ": " + text, "/grupos/" + groupId + "?aba=chat", "chat:" + groupId, true);
    }

    /** "Seu dia: 3 compromissos, 2 contas vencendo e 1 aviso" (resumo antigo, sem partes: "N avisos para ver"). */
    private static String digestText(Map<String, String> data) {
        if (!data.containsKey("parts")) {
            String count = data.getOrDefault("count", "0");
            return "Seu resumo do dia: " + count + ("1".equals(count) ? " aviso" : " avisos") + " para ver";
        }
        List<String> items = partTexts(data.get("parts"));
        int notices = number(data.get("notices"));
        if (notices > 0) items.add(notices + (notices == 1 ? " aviso" : " avisos"));
        return "Seu dia: " + join(items);
    }

    /** "Sua semana: 12 tarefas concluídas. Vem aí 5 compromissos e 2 contas vencendo". */
    private static String weekText(Map<String, String> data) {
        int done = number(data.get("done"));
        List<String> ahead = partTexts(data.get("parts"));
        String past = done > 0 ? done + (done == 1 ? " tarefa concluída" : " tarefas concluídas") : null;
        String next = ahead.isEmpty() ? null : "vem aí " + join(ahead);
        if (past == null) return next == null ? "Seu resumo da semana" : "Sua semana: " + next;
        return "Sua semana: " + past + (next == null ? "" : ". " + Character.toUpperCase(next.charAt(0)) + next.substring(1));
    }

    /** Até {@link #MAX_PARTS} partes na ordem fixa; o resto vira "mais N itens". */
    private static List<String> partTexts(String parts) {
        Map<String, Integer> counts = new HashMap<>();
        if (parts != null && !parts.isBlank()) {
            for (String item : parts.split(",")) {
                String[] pair = item.split(":");
                if (pair.length == 2) counts.put(pair[0], number(pair[1]));
            }
        }
        List<String> texts = new ArrayList<>();
        int rest = 0;
        for (String[] label : PART_LABELS) {
            int n = counts.getOrDefault(label[0], 0);
            if (n <= 0) continue;
            if (texts.size() < MAX_PARTS) texts.add(n + " " + (n == 1 ? label[1] : label[2]));
            else rest += n;
        }
        if (rest > 0) texts.add("mais " + rest + (rest == 1 ? " item" : " itens"));
        return texts;
    }

    private static String join(List<String> items) {
        if (items.isEmpty()) return "nada novo";
        if (items.size() == 1) return items.getFirst();
        return String.join(", ", items.subList(0, items.size() - 1)) + " e " + items.getLast();
    }

    private static int number(String value) {
        try {
            return value == null ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String deliveryText(Map<String, String> data) {
        return switch (data.getOrDefault("status", "")) {
            case "OUT_FOR_DELIVERY" -> "Saiu para entrega";
            case "PICKUP" -> "Chegou e está disponível para retirada";
            case "DELIVERED" -> "Entregue";
            case "FAILED" -> "Tentativa de entrega sem sucesso";
            case "EXCEPTION" -> "Problema na entrega: " + data.getOrDefault("text", "confira o rastreio");
            case "EXPIRED" -> "O rastreio parou de atualizar";
            case "TAX" -> "Aguardando pagamento de imposto ou taxa";
            case "STALLED" -> "Sem novidades há " + data.getOrDefault("days", "") + " dias";
            default -> data.getOrDefault("text", "Novidade no rastreio");
        };
    }

    private static String vehicleText(Map<String, String> data) {
        String name = data.getOrDefault("name", "");
        boolean due = "DUE".equals(data.get("stage"));
        if ("DOCUMENT".equals(data.get("kind"))) return name + (due ? " venceu" : " vence") + onDay(data);
        String km = data.get("kmLeft");
        String tail = km != null && !km.startsWith("-") && !"0".equals(km) ? " (faltam " + km + " km)" : onDay(data);
        return (due ? "Passou da hora: " : "Está chegando: ") + name + tail;
    }

    private static String cardText(Map<String, String> data) {
        return switch (data.getOrDefault("kind", "")) {
            case "CLOSING" -> "A fatura fecha" + onDay(data) + " com " + money(data);
            case "DUE" -> "A fatura de " + money(data) + " vence" + onDay(data);
            case "BUDGET" -> "A fatura chegou a " + data.getOrDefault("percent", "") + "% da meta: " + money(data);
            default -> "Novidade na fatura";
        };
    }

    private static String priceText(Map<String, String> data) {
        String store = data.get("store") == null ? "" : " em " + data.get("store");
        return "TARGET".equals(data.get("kind")) ? "Chegou no seu preço: " + money(data) + store
                : "Caiu " + data.getOrDefault("percent", "") + "%: " + money(data) + store;
    }

    private static String vehicleLink(Map<String, String> data) {
        return "/veiculos/" + URLEncoder.encode(data.getOrDefault("vehicleId", ""), StandardCharsets.UTF_8);
    }

    private static String provider(Map<String, String> data) {
        return switch (data.getOrDefault("provider", "")) {
            case "GOOGLE" -> "Google Agenda";
            case "GITLAB" -> "GitLab";
            case "GITHUB" -> "GitHub";
            case "DUOLINGO" -> "Duolingo";
            default -> "";
        };
    }

    private static String accountTag(NotificationType type, Map<String, String> data) {
        return type.name() + ":" + data.getOrDefault("accountId", "");
    }

    private static String devTitle(Map<String, String> data) {
        return data.getOrDefault("projectName", APP);
    }

    private static String devItem(Map<String, String> data) {
        String number = data.get("number");
        String title = data.getOrDefault("title", data.getOrDefault("branch", ""));
        return (number == null ? "" : "!" + number + " ") + title + " (" + data.getOrDefault("repoName", "") + ")";
    }

    private static String devLink(Map<String, String> data) {
        return "/dev/" + URLEncoder.encode(data.getOrDefault("projectId", ""), StandardCharsets.UTF_8);
    }

    private static String devTag(NotificationType type, Map<String, String> data) {
        return type.name() + ":" + data.getOrDefault("repoName", "") + ":" + data.getOrDefault("number", data.getOrDefault("branch", ""));
    }

    private static String project(Map<String, String> data) {
        return data.getOrDefault("projectName", "");
    }

    private static String projectLink(Map<String, String> data) {
        return "/arquitetura/" + URLEncoder.encode(data.getOrDefault("projectId", ""), StandardCharsets.UTF_8);
    }

    private static String projectTag(NotificationType type, Map<String, String> data) {
        return type.name() + ":" + data.getOrDefault("projectId", "");
    }

    private static String importTag(NotificationType type, Map<String, String> data) {
        return type.name() + ":" + data.getOrDefault("draftId", "");
    }

    private static String taskLink(Map<String, String> data, UUID groupId) {
        String id = URLEncoder.encode(data.getOrDefault("taskId", ""), StandardCharsets.UTF_8);
        return groupId == null ? "/tarefas?tarefa=" + id : "/grupos/" + groupId + "?aba=tarefas&tarefa=" + id;
    }

    private static String financingLink(Map<String, String> data, UUID groupId) {
        String id = URLEncoder.encode(data.getOrDefault("financingId", ""), StandardCharsets.UTF_8);
        return groupId == null ? "/financiamentos/" + id : "/grupos/" + groupId + "/financiamentos/" + id;
    }

    private static String money(Map<String, String> data) {
        try {
            return NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(new BigDecimal(data.getOrDefault("amount", "0")))
                    .replace('\u00a0', ' ');
        } catch (NumberFormatException e) {
            return "";
        }
    }

    private static String onDay(Map<String, String> data) {
        String date = data.get("date");
        if (date == null || date.length() != 10) return "";
        return " (" + date.substring(8, 10) + "/" + date.substring(5, 7) + "/" + date.substring(0, 4) + ")";
    }

    private static String time(Map<String, String> data) {
        String time = data.getOrDefault("time", "");
        return time.length() >= 5 ? time.substring(0, 5) : time;
    }
}
