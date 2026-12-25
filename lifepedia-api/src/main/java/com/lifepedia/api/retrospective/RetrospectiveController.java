package com.lifepedia.api.retrospective;

import com.lifepedia.api.retrospective.RetrospectiveDtos.Retrospective;
import com.lifepedia.api.shared.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Retrospectiva do ano de quem está logado (só os dados da própria pessoa). */
@RestController
@RequestMapping("/api/retrospective")
public class RetrospectiveController {

    private final RetrospectiveService service;

    public RetrospectiveController(RetrospectiveService service) {
        this.service = service;
    }

    /** Ano padrão (em janeiro, o que acabou). */
    @GetMapping
    public Retrospective current(@AuthenticationPrincipal Jwt jwt) {
        return service.current(CurrentUser.id(jwt));
    }

    @GetMapping("/{year}")
    public Retrospective of(@AuthenticationPrincipal Jwt jwt, @PathVariable int year) {
        return service.of(CurrentUser.id(jwt), year);
    }
}
