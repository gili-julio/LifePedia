package com.lifepedia.api.notification;

import com.lifepedia.api.notification.NotificationType.Lock;
import com.lifepedia.api.notification.digest.DigestSection;
import com.lifepedia.api.user.AppModule;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class NotificationSettingsDtos {

    /** Horário "HH:mm" (00:00 a 23:59). */
    static final String TIME = "^([01]\\d|2[0-3]):[0-5]\\d$";
    private static final String TIME_MESSAGE = "Horário inválido (use HH:mm).";
    private static final String WEEKDAY_MESSAGE = "Dia da semana inválido (1 = segunda a 7 = domingo).";

    private NotificationSettingsDtos() {
    }

    /**
     * @param timeZone      fuso IANA (ex.: America/Sao_Paulo) em que valem o silêncio e o resumo
     * @param modes         modo de cada tipo; tipo ausente = "Na hora"; tipo travado só aceita {@code IMMEDIATE}
     * @param digestOff     partes tiradas do resumo do dia (nulo = mantém as gravadas)
     * @param weeklyEnabled resumo da semana ligado (nulo = mantém)
     * @param weeklyDay     dia ISO do resumo da semana, 1 = segunda a 7 = domingo (nulo = mantém)
     * @param homeCard      cartão "Seu dia" no Início (nulo = mantém; grava no layout do Início, como o {@code DAY_DIGEST})
     */
    public record SettingsRequest(
            @NotNull(message = "Informe se o silêncio está ligado.") Boolean quietEnabled,
            @NotNull(message = TIME_MESSAGE) @Pattern(regexp = TIME, message = TIME_MESSAGE) String quietStart,
            @NotNull(message = TIME_MESSAGE) @Pattern(regexp = TIME, message = TIME_MESSAGE) String quietEnd,
            @NotNull(message = TIME_MESSAGE) @Pattern(regexp = TIME, message = TIME_MESSAGE) String digestTime,
            @NotBlank(message = "Informe o fuso.") @Size(max = 64) String timeZone,
            @NotNull @Size(max = 60) Map<@NotNull NotificationType, @NotNull NotificationMode> modes,
            @Size(max = 20) Set<@NotNull DigestSection> digestOff,
            Boolean weeklyEnabled,
            @Min(value = 1, message = WEEKDAY_MESSAGE) @Max(value = 7, message = WEEKDAY_MESSAGE) Integer weeklyDay,
            Boolean homeCard) {
    }

    /**
     * @param types      tipos que aparecem nas preferências, na ordem do enum
     * @param next       próximo resumo do dia
     * @param digestOff  partes tiradas do resumo do dia
     * @param weeklyDay  dia ISO do resumo da semana (1 = segunda)
     * @param nextWeekly próximo resumo da semana (nulo com ele desligado)
     */
    public record SettingsResponse(boolean quietEnabled, String quietStart, String quietEnd, String digestTime,
                                   String timeZone, List<TypeSetting> types, NextDigest next, List<DigestSection> digestOff,
                                   boolean weeklyEnabled, int weeklyDay, boolean homeCard, NextWeekly nextWeekly) {
    }

    /**
     * @param at    quando aparece no sino (no fim do silêncio, se o horário cair nele)
     * @param quiet o horário cai no silêncio (sai sem push)
     */
    public record NextWeekly(OffsetDateTime at, boolean quiet) {
    }

    /**
     * @param module módulo do aviso (nulo nos travados)
     * @param lock   por que não dá para mudar (nulo = a pessoa escolhe)
     */
    public record TypeSetting(NotificationType type, AppModule module, NotificationMode mode, Lock lock) {
    }

    /**
     * @param at    quando aparece no sino (no fim do silêncio, se o horário do resumo cair nele)
     * @param count avisos guardados até agora (o resumo não sai sem nada)
     * @param quiet o horário do resumo cai no silêncio (sai sem push, em {@code at})
     */
    public record NextDigest(OffsetDateTime at, long count, boolean quiet) {
    }

    /** Preferências no arquivo da conta (só registro). */
    public record SettingsExport(boolean quietEnabled, String quietStart, String quietEnd, String digestTime, String timeZone,
                                 Map<NotificationType, NotificationMode> modes, List<DigestSection> digestOff,
                                 boolean weeklyEnabled, int weeklyDay, boolean homeCard) {
    }
}
