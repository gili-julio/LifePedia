package com.lifepedia.api.config;

import com.lifepedia.api.admin.AdminAccess;
import com.lifepedia.api.auth.TokenService;
import com.lifepedia.api.auth.UserSessionRepository;
import com.lifepedia.api.shared.RateLimiter;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.Cookie;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.util.WebUtils;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** JWT HS256 via cookie HttpOnly (navegador) ou {@code Authorization: Bearer}. */
@Configuration
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class, AuthProperties.class, GoogleProperties.class})
public class SecurityConfig {

    /** Token ignorado aqui, para cookie vencido não bloquear o login. */
    private static final Set<String> PUBLIC_AUTH_PATHS = Set.of("/api/auth/login", "/api/auth/register", "/api/auth/google",
            "/api/auth/logout");
    private static final String AUTH_CONFIG = "/api/auth/config";
    /** Link público da maquete (arquitetura): só GET, token aleatório no caminho, limite por IP no controller. */
    private static final String PUBLIC_MODELS = "/api/public/architecture/";
    /** Volta do Google: chega de outro site sem o cookie (SameSite=Strict); a pessoa vem do state cifrado. */
    private static final String GOOGLE_CALLBACK = "/api/integrations/google/callback";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, RateLimiter rateLimiter, AuthProperties authProperties,
                                            AdminAccess adminAccess) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                // HSTS só no nginx (um cabeçalho, sem includeSubDomains)
                .headers(h -> h.httpStrictTransportSecurity(hsts -> hsts.disable()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, PUBLIC_AUTH_PATHS.toArray(String[]::new)).permitAll()
                        .requestMatchers(AUTH_CONFIG).permitAll()
                        .requestMatchers(HttpMethod.GET, PUBLIC_MODELS + "**").permitAll()
                        .requestMatchers(HttpMethod.GET, GOOGLE_CALLBACK).permitAll()
                        .requestMatchers("/actuator/health", "/error").permitAll()
                        .requestMatchers("/api/admin/**").access(adminAccess)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .addFilterBefore(new SecurityFilters.RequireCustomHeaderFilter(), BearerTokenAuthenticationFilter.class)
                .addFilterBefore(new SecurityFilters.AuthRateLimitFilter(rateLimiter, authProperties),
                        BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    BearerTokenResolver bearerTokenResolver(AuthProperties properties) {
        DefaultBearerTokenResolver headerResolver = new DefaultBearerTokenResolver();
        return request -> {
            String uri = request.getRequestURI();
            if (PUBLIC_AUTH_PATHS.contains(uri) || AUTH_CONFIG.equals(uri) || GOOGLE_CALLBACK.equals(uri)
                    || uri.startsWith(PUBLIC_MODELS)) {
                return null;
            }
            String fromHeader = headerResolver.resolve(request);
            if (fromHeader != null) return fromHeader;
            Cookie cookie = WebUtils.getCookie(request, properties.cookieName());
            return cookie != null && !cookie.getValue().isBlank() ? cookie.getValue() : null;
        };
    }

    @Bean
    SecretKey jwtSecretKey(JwtProperties properties) {
        return new SecretKeySpec(properties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    /**
     * Além de assinatura, validade e emissor: a sessão ({@code sid}) ainda existe e a conta não está bloqueada. Logout,
     * conta excluída e bloqueio apagam a sessão, então o token antigo dá 401.
     */
    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSecretKey, JwtProperties properties, UserSessionRepository sessions) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> sessionActive = jwt -> {
            try {
                UUID sid = UUID.fromString(jwt.getClaimAsString(TokenService.SESSION_CLAIM));
                if (sessions.isActive(sid, Instant.now())) return OAuth2TokenValidatorResult.success();
            } catch (IllegalArgumentException | NullPointerException ignored) {
                // sid ausente ou inválido
            }
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Sessão encerrada.", null));
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(properties.issuer()), sessionActive));
        return decoder;
    }

    /** BCrypt com o custo de {@code lifepedia.auth.bcrypt-strength}; hashes antigos são atualizados no login. */
    @Bean
    PasswordEncoder passwordEncoder(AuthProperties properties) {
        return new BCryptPasswordEncoder(properties.bcryptStrength());
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", SecurityFilters.CSRF_HEADER, "X-Auth-Mode"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
