package com.lifepedia.api.user;

import com.lifepedia.api.auth.AuthDtos.GoogleLinkRequest;
import com.lifepedia.api.auth.AuthDtos.PasswordChangeRequest;
import com.lifepedia.api.auth.AuthDtos.SessionsInfo;
import com.lifepedia.api.auth.AuthService;
import com.lifepedia.api.auth.TokenService;
import com.lifepedia.api.shared.CurrentUser;
import com.lifepedia.api.shared.image.Images;
import com.lifepedia.api.user.UserDtos.HomeLayoutRequest;
import com.lifepedia.api.user.UserDtos.PreferencesRequest;
import com.lifepedia.api.user.UserDtos.TermsRequest;
import com.lifepedia.api.user.UserDtos.UpdateProfileRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;
    private final AuthService auth;
    private final TokenService tokens;

    public UserController(UserService service, AuthService auth, TokenService tokens) {
        this.service = service;
        this.auth = auth;
        this.tokens = tokens;
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return UserResponse.from(service.find(CurrentUser.id(jwt)));
    }

    /** Nome e @username (obrigatório; completa o cadastro de contas antigas). */
    @PutMapping("/me")
    public UserResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest request) {
        return service.updateProfile(CurrentUser.id(jwt), request);
    }

    /** Multipart {@code file}: JPEG/PNG até 1 MB (o front envia já cortada em 512×512). */
    @PutMapping(value = "/me/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponse setImage(@AuthenticationPrincipal Jwt jwt, @RequestParam("file") MultipartFile file) {
        return service.setImage(CurrentUser.id(jwt), Images.uploadBytes(file));
    }

    @DeleteMapping("/me/image")
    public UserResponse removeImage(@AuthenticationPrincipal Jwt jwt) {
        return service.removeImage(CurrentUser.id(jwt));
    }

    @PutMapping("/me/preferences")
    public UserResponse updatePreferences(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PreferencesRequest request) {
        return service.updatePreferences(CurrentUser.id(jwt), request);
    }

    /** Cartões do Início: ordem e escondidos (valem em todos os aparelhos). */
    @PutMapping("/me/home-layout")
    public UserResponse updateHomeLayout(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody HomeLayoutRequest request) {
        return service.updateHomeLayout(CurrentUser.id(jwt), request);
    }

    @PutMapping("/me/terms")
    public UserResponse acceptTerms(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TermsRequest request) {
        return service.acceptTerms(CurrentUser.id(jwt), request.version());
    }

    /** Vincula a conta Google do ID token (botão do Google no perfil). */
    @PutMapping("/me/google")
    public UserResponse linkGoogle(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GoogleLinkRequest request) {
        return auth.linkGoogle(CurrentUser.id(jwt), request.credential());
    }

    /** Só para conta com senha (conta criada pelo Google ficaria sem como entrar). */
    @DeleteMapping("/me/google")
    public UserResponse unlinkGoogle(@AuthenticationPrincipal Jwt jwt) {
        return auth.unlinkGoogle(CurrentUser.id(jwt));
    }

    /** Troca a senha (ou cria, em conta sem senha) e encerra as outras sessões; a deste aparelho continua. */
    @PutMapping("/me/password")
    public UserResponse changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PasswordChangeRequest request) {
        return auth.changePassword(CurrentUser.id(jwt), TokenService.sessionId(jwt), request);
    }

    /** Quantas outras sessões (aparelhos ou navegadores) estão abertas. */
    @GetMapping("/me/sessions")
    public SessionsInfo sessions(@AuthenticationPrincipal Jwt jwt) {
        return new SessionsInfo(tokens.countOthers(CurrentUser.id(jwt), TokenService.sessionId(jwt)));
    }

    /** Sai de todos os outros aparelhos (a sessão deste continua). */
    @DeleteMapping("/me/sessions")
    public ResponseEntity<Void> revokeOtherSessions(@AuthenticationPrincipal Jwt jwt) {
        tokens.revokeOthers(CurrentUser.id(jwt), TokenService.sessionId(jwt));
        return ResponseEntity.noContent().build();
    }

    /** Qualquer usuário logado. A URL leva {@code ?v=} (versão), então pode ficar em cache. */
    @GetMapping("/{userId}/image")
    public ResponseEntity<byte[]> image(@PathVariable UUID userId) {
        return service.image(userId).response();
    }
}
