package com.lifepedia.api.integration;

import com.lifepedia.api.integration.IntegrationDtos.AccountResponse;
import com.lifepedia.api.integration.IntegrationDtos.DuolingoRequest;
import com.lifepedia.api.integration.IntegrationDtos.EventResponse;
import com.lifepedia.api.integration.IntegrationDtos.GoogleStart;
import com.lifepedia.api.integration.IntegrationDtos.LabelRequest;
import com.lifepedia.api.integration.IntegrationDtos.Overview;
import com.lifepedia.api.integration.IntegrationDtos.ReconnectRequest;
import com.lifepedia.api.integration.IntegrationDtos.Summary;
import com.lifepedia.api.integration.IntegrationDtos.SyncEntry;
import com.lifepedia.api.integration.IntegrationDtos.TokenRequest;
import com.lifepedia.api.integration.IntegrationService.GoogleConsent;
import com.lifepedia.api.shared.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/integrations")
public class IntegrationController {

    private final IntegrationService service;
    private final GoogleStateCookie stateCookie;

    public IntegrationController(IntegrationService service, GoogleStateCookie stateCookie) {
        this.service = service;
        this.stateCookie = stateCookie;
    }

    @GetMapping
    public Overview overview(@AuthenticationPrincipal Jwt jwt) {
        return service.overview(CurrentUser.id(jwt));
    }

    @GetMapping("/summary")
    public Summary summary(@AuthenticationPrincipal Jwt jwt) {
        return service.summary(CurrentUser.id(jwt));
    }

    @PostMapping("/gitlab")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse gitlab(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TokenRequest request) {
        return service.connectToken(CurrentUser.id(jwt), IntegrationProvider.GITLAB, request);
    }

    @PostMapping("/github")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse github(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TokenRequest request) {
        return service.connectToken(CurrentUser.id(jwt), IntegrationProvider.GITHUB, request);
    }

    @PostMapping("/duolingo")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse duolingo(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DuolingoRequest request) {
        return service.connectDuolingo(CurrentUser.id(jwt), request);
    }

    /** Endereço do consentimento; o cookie curto com o {@code nonce} prende a volta a este navegador. */
    @PostMapping("/google/start")
    public ResponseEntity<GoogleStart> googleStart(@AuthenticationPrincipal Jwt jwt) {
        GoogleConsent consent = service.googleStart(CurrentUser.id(jwt));
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, stateCookie.issue(consent.nonce()).toString())
                .body(new GoogleStart(consent.url()));
    }

    /** Volta do consentimento do Google (rota pública: a pessoa vem do {@code state} cifrado + cookie do navegador). */
    @GetMapping("/google/callback")
    public ResponseEntity<Void> googleCallback(@RequestParam(required = false) String code,
                                               @RequestParam(required = false) String state,
                                               @RequestParam(required = false) String error,
                                               @CookieValue(name = GoogleStateCookie.NAME, required = false) String nonce) {
        String target = service.googleCallback(code, state, error, nonce);
        return ResponseEntity.status(HttpStatus.FOUND).header(HttpHeaders.LOCATION, target)
                .header(HttpHeaders.SET_COOKIE, stateCookie.expired().toString()).build();
    }

    @PutMapping("/{id}")
    public AccountResponse label(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody LabelRequest request) {
        return service.label(CurrentUser.id(jwt), id, request);
    }

    @PutMapping("/{id}/token")
    public AccountResponse reconnect(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                     @Valid @RequestBody ReconnectRequest request) {
        return service.reconnect(CurrentUser.id(jwt), id, request);
    }

    @PostMapping("/{id}/sync")
    public AccountResponse sync(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.syncNow(CurrentUser.id(jwt), id);
    }

    @GetMapping("/{id}/syncs")
    public List<SyncEntry> history(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.history(CurrentUser.id(jwt), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disconnect(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.disconnect(CurrentUser.id(jwt), id);
    }

    @GetMapping("/calendar")
    public List<EventResponse> calendar(@AuthenticationPrincipal Jwt jwt,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.calendar(CurrentUser.id(jwt), from, to);
    }
}
