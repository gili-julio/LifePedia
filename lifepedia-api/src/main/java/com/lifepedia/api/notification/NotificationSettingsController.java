package com.lifepedia.api.notification;

import com.lifepedia.api.notification.NotificationSettingsDtos.SettingsRequest;
import com.lifepedia.api.notification.NotificationSettingsDtos.SettingsResponse;
import com.lifepedia.api.shared.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Preferências de notificação da pessoa logada (não há rota por id: só as próprias). */
@RestController
@RequestMapping("/api/notifications/settings")
public class NotificationSettingsController {

    private final NotificationSettingsService service;

    public NotificationSettingsController(NotificationSettingsService service) {
        this.service = service;
    }

    @GetMapping
    public SettingsResponse get(@AuthenticationPrincipal Jwt jwt) {
        return service.get(CurrentUser.id(jwt));
    }

    @PutMapping
    public SettingsResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SettingsRequest request) {
        return service.update(CurrentUser.id(jwt), request);
    }
}
