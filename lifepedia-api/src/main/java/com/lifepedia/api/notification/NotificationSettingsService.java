package com.lifepedia.api.notification;

import com.lifepedia.api.notification.NotificationSettingsDtos.NextDigest;
import com.lifepedia.api.notification.NotificationSettingsDtos.NextWeekly;
import com.lifepedia.api.notification.NotificationSettingsDtos.SettingsExport;
import com.lifepedia.api.notification.NotificationSettingsDtos.SettingsRequest;
import com.lifepedia.api.notification.NotificationSettingsDtos.SettingsResponse;
import com.lifepedia.api.notification.NotificationSettingsDtos.TypeSetting;
import com.lifepedia.api.notification.NotificationType.Lock;
import com.lifepedia.api.shared.BusinessException;
import com.lifepedia.api.shared.NotFoundException;
import com.lifepedia.api.user.HomeCard;
import com.lifepedia.api.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Preferências de notificação da própria pessoa (sempre pelo id do JWT). */
@Service
public class NotificationSettingsService {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final NotificationSettingsRepository repository;
    private final NotificationRepository notifications;
    private final NotificationPolicy policy;
    private final UserRepository users;
    private final Clock clock;

    public NotificationSettingsService(NotificationSettingsRepository repository, NotificationRepository notifications,
                                       NotificationPolicy policy, UserRepository users, Clock clock) {
        this.repository = repository;
        this.notifications = notifications;
        this.policy = policy;
        this.users = users;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SettingsResponse get(UUID userId) {
        return response(userId, repository.findById(userId).orElse(null));
    }

    /** Grava as preferências; o que está guardado pelo silêncio passa a esperar o fim do silêncio novo (fora dele, aparece já). */
    @Transactional
    public SettingsResponse update(UUID userId, SettingsRequest request) {
        if (!ZoneId.getAvailableZoneIds().contains(request.timeZone())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Fuso horário desconhecido.");
        }
        LocalTime quietStart = LocalTime.parse(request.quietStart());
        LocalTime quietEnd = LocalTime.parse(request.quietEnd());
        if (Boolean.TRUE.equals(request.quietEnabled()) && quietStart.equals(quietEnd)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "O silêncio precisa começar e terminar em horários diferentes.");
        }
        request.modes().forEach((type, mode) -> {
            if (type.locked() && mode != NotificationMode.IMMEDIATE) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Este aviso não pode ser desligado nem ir para o resumo.");
            }
        });
        NotificationSettings settings = repository.findById(userId).orElseGet(() -> new NotificationSettings(userId));
        settings.update(request.quietEnabled(), quietStart, quietEnd, LocalTime.parse(request.digestTime()),
                request.timeZone(), request.modes());
        settings.updateSummary(request.digestOff() == null ? settings.digestOff() : request.digestOff(),
                request.weeklyEnabled() == null ? settings.isWeeklyEnabled() : request.weeklyEnabled(),
                request.weeklyDay() == null ? settings.getWeeklyDay() : DayOfWeek.of(request.weeklyDay()));
        if (request.homeCard() != null && users.showHomeCard(userId, HomeCard.DAY_DIGEST.name(), request.homeCard()) == 0) {
            throw new NotFoundException("Usuário não encontrado.");
        }
        NotificationSettings saved = repository.save(settings);
        Instant now = clock.instant();
        Instant heldUntil = policy.quietUntil(saved, now);
        notifications.rehold(userId, now.atOffset(ZoneOffset.UTC), (heldUntil == null ? now : heldUntil).atOffset(ZoneOffset.UTC));
        return response(userId, repository.findById(userId).orElse(saved));
    }

    @Transactional(readOnly = true)
    public SettingsExport exportData(UUID userId) {
        NotificationSettings s = repository.findById(userId).orElse(null);
        boolean homeCard = dayCard(userId);
        if (s == null) {
            return new SettingsExport(false, format(NotificationSettings.DEFAULT_QUIET_START),
                    format(NotificationSettings.DEFAULT_QUIET_END), format(NotificationSettings.DEFAULT_DIGEST_TIME),
                    policy.zone((NotificationSettings) null).getId(), Map.of(), List.of(), false,
                    NotificationSettings.DEFAULT_WEEKLY_DAY.getValue(), homeCard);
        }
        return new SettingsExport(s.isQuietEnabled(), format(s.getQuietStart()), format(s.getQuietEnd()),
                format(s.getDigestTime()), policy.zone(s).getId(), s.modes(), List.copyOf(s.digestOff()), s.isWeeklyEnabled(),
                s.getWeeklyDay().getValue(), homeCard);
    }

    private SettingsResponse response(UUID userId, NotificationSettings s) {
        ZoneId zone = policy.zone(s);
        LocalTime digestTime = s == null ? NotificationSettings.DEFAULT_DIGEST_TIME : s.getDigestTime();
        List<TypeSetting> types = Arrays.stream(NotificationType.values()).filter(t -> t.lock() != Lock.SYSTEM)
                .map(t -> new TypeSetting(t, t.module(), t.locked() || s == null ? NotificationMode.IMMEDIATE : s.mode(t), t.lock()))
                .toList();
        Instant at = NotificationTimes.nextDigest(digestTime, zone, s == null ? null : s.getLastDigestDate(), clock.instant())
                .toInstant();
        Instant quietEnd = policy.quietUntil(s, at);
        NextDigest next = new NextDigest((quietEnd == null ? at : quietEnd).atZone(zone).toOffsetDateTime(),
                notifications.countPendingDigest(userId), quietEnd != null);
        boolean weekly = s != null && s.isWeeklyEnabled();
        DayOfWeek weeklyDay = s == null ? NotificationSettings.DEFAULT_WEEKLY_DAY : s.getWeeklyDay();
        NextWeekly nextWeekly = null;
        if (weekly) {
            Instant weekAt = NotificationTimes.nextWeekly(digestTime, zone, weeklyDay, s.getLastWeeklyDate(), clock.instant())
                    .toInstant();
            Instant weekQuiet = policy.quietUntil(s, weekAt);
            nextWeekly = new NextWeekly((weekQuiet == null ? weekAt : weekQuiet).atZone(zone).toOffsetDateTime(), weekQuiet != null);
        }
        return new SettingsResponse(s != null && s.isQuietEnabled(),
                format(s == null ? NotificationSettings.DEFAULT_QUIET_START : s.getQuietStart()),
                format(s == null ? NotificationSettings.DEFAULT_QUIET_END : s.getQuietEnd()),
                format(digestTime), zone.getId(), types, next, s == null ? List.of() : List.copyOf(s.digestOff()), weekly,
                weeklyDay.getValue(), dayCard(userId), nextWeekly);
    }

    /** Lido direto do banco: o update do cartão não passa pela entidade. */
    private boolean dayCard(UUID userId) {
        String hidden = users.homeHidden(userId);
        if (hidden == null) throw new NotFoundException("Usuário não encontrado.");
        return !Arrays.asList(hidden.split(",")).contains(HomeCard.DAY_DIGEST.name());
    }

    private static String format(LocalTime time) {
        return time.format(HH_MM);
    }
}
