package com.lifepedia.api.notification.digest;

import com.lifepedia.api.notification.digest.DigestDtos.DigestResponse;
import com.lifepedia.api.shared.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Resumo do dia e da semana da pessoa logada (sempre pelo id do JWT; resumo de outra pessoa = 404). */
@RestController
public class DigestController {

    private final DigestViewService service;

    public DigestController(DigestViewService service) {
        this.service = service;
    }

    /** Hoje, sem gerar aviso (tela "Seu dia" e cartão do Início). */
    @GetMapping("/api/digest/today")
    public DigestResponse today(@AuthenticationPrincipal Jwt jwt) {
        return service.today(CurrentUser.id(jwt));
    }

    /** Os próximos 7 dias e os 7 que passaram, sem gerar aviso. */
    @GetMapping("/api/digest/week")
    public DigestResponse week(@AuthenticationPrincipal Jwt jwt) {
        return service.week(CurrentUser.id(jwt));
    }

    /** Resumo do dia ou da semana aberto pelo aviso (404 para outro tipo ou de outra pessoa). */
    @GetMapping("/api/notifications/{id}/digest")
    public DigestResponse digest(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.digest(CurrentUser.id(jwt), id);
    }
}
