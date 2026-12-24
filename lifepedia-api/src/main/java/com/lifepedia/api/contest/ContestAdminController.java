package com.lifepedia.api.contest;

import com.lifepedia.api.contest.ContestDtos.AdminQuestion;
import com.lifepedia.api.contest.ContestDtos.ClassifyRequest;
import com.lifepedia.api.contest.ContestDtos.ClassifyResult;
import com.lifepedia.api.contest.ContestDtos.GenerateRequest;
import com.lifepedia.api.contest.ContestDtos.GenerateResult;
import com.lifepedia.api.contest.ContestDtos.ImportRequest;
import com.lifepedia.api.contest.ContestDtos.ImportResult;
import com.lifepedia.api.contest.ContestDtos.QuestionRequest;
import com.lifepedia.api.contest.ContestDtos.Settings;
import com.lifepedia.api.contest.ContestDtos.SettingsRequest;
import com.lifepedia.api.contest.ContestQuestion.Difficulty;
import com.lifepedia.api.contest.ContestQuestion.Kind;
import com.lifepedia.api.contest.ContestQuestion.Origin;
import com.lifepedia.api.contest.ContestQuestion.Status;
import com.lifepedia.api.contest.ContestService.Filter;
import com.lifepedia.api.shared.BusinessException;
import com.lifepedia.api.shared.CurrentUser;
import com.lifepedia.api.shared.PageResponse;
import com.lifepedia.api.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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

import java.util.UUID;

/** Base de questões do Concursos (só admin; a cadeia de segurança já barra quem não é, aqui confere de novo). */
@RestController
@RequestMapping("/api/admin/contests")
public class ContestAdminController {

    public record StatusRequest(@NotNull(message = "Escolha a situação.") Status status) {
    }

    private final ContestAdminService service;
    private final UserRepository users;

    public ContestAdminController(ContestAdminService service, UserRepository users) {
        this.service = service;
        this.users = users;
    }

    @GetMapping("/questions")
    public PageResponse<AdminQuestion> questions(@AuthenticationPrincipal Jwt jwt,
                                                 @RequestParam(defaultValue = "PUBLISHED") Status status,
                                                 @RequestParam(required = false) String discipline,
                                                 @RequestParam(required = false) Difficulty difficulty,
                                                 @RequestParam(required = false) Kind kind,
                                                 @RequestParam(required = false) Origin origin,
                                                 @RequestParam(required = false) String q,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(defaultValue = "recent") String sort) {
        admin(jwt);
        Filter filter = new Filter(discipline, null, difficulty, kind, origin, null, null, null, q, null, true, status);
        return service.page(filter, page, size, sort);
    }

    @GetMapping("/questions/{id}")
    public AdminQuestion question(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        admin(jwt);
        return service.get(id);
    }

    @PostMapping("/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminQuestion create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody QuestionRequest request) {
        return service.create(admin(jwt), request);
    }

    @PutMapping("/questions/{id}")
    public AdminQuestion update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody QuestionRequest request) {
        return service.update(admin(jwt), id, request);
    }

    @PutMapping("/questions/{id}/status")
    public AdminQuestion status(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        return service.setStatus(admin(jwt), id, request.status());
    }

    @DeleteMapping("/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.delete(admin(jwt), id);
    }

    @PostMapping("/import")
    public ImportResult importFiles(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ImportRequest request) {
        return service.importFiles(admin(jwt), request);
    }

    @PostMapping("/generate")
    public GenerateResult generate(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GenerateRequest request) {
        return service.generate(admin(jwt), request);
    }

    @PostMapping("/classify")
    public ClassifyResult classify(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ClassifyRequest request) {
        return service.classify(admin(jwt), request);
    }

    @GetMapping("/settings")
    public Settings settings(@AuthenticationPrincipal Jwt jwt) {
        admin(jwt);
        return service.settings();
    }

    @PutMapping("/settings")
    public Settings updateSettings(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SettingsRequest request) {
        return service.updateSettings(admin(jwt), request);
    }

    /** Segunda barreira, caso a rota escape do filtro. */
    private UUID admin(Jwt jwt) {
        UUID id = CurrentUser.id(jwt);
        if (!users.isActiveAdmin(id)) throw new BusinessException(HttpStatus.FORBIDDEN, "Acesso restrito a administradores.");
        return id;
    }
}
