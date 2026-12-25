package com.lifepedia.api;

import com.jayway.jsonpath.JsonPath;
import com.lifepedia.api.auth.GoogleIdentity;
import com.lifepedia.api.auth.GoogleTokenVerifier;
import com.lifepedia.api.chat.ChatStreams;
import com.lifepedia.api.delivery.CepClient;
import com.lifepedia.api.delivery.Track17Client;
import com.lifepedia.api.financing.BcbClient;
import com.lifepedia.api.integration.code.GitHubClient;
import com.lifepedia.api.integration.code.GitLabClient;
import com.lifepedia.api.integration.duolingo.DuolingoClient;
import com.lifepedia.api.integration.google.GoogleCalendarClient;
import com.lifepedia.api.notification.push.PushGateway;
import com.lifepedia.api.notification.push.PushService;
import com.lifepedia.api.planning.LinkPreviewService;
import com.lifepedia.api.planning.PriceReferenceService;
import com.lifepedia.api.shared.ai.GeminiClient;
import com.lifepedia.api.shared.net.SafeHttpClient;
import com.lifepedia.api.vehicle.FipeClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigInteger;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;

/** Base dos testes de integração: um contexto só para todas as classes; mock novo entra aqui (spy: simule com {@code doReturn}). */
@ActiveProfiles("test")
abstract class ApiTestSupport {

    static final String CSRF = "X-Requested-With";
    /** Mesmo e-mail de {@code lifepedia.admin.email} no perfil de teste. */
    static final String FIXED_ADMIN_EMAIL = "admin-fixo@lifepedia.dev";
    static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    /** Chaves VAPID geradas a cada execução (push ligado em todos os testes, com o envio no {@link PushGateway} simulado). */
    static final KeyPair VAPID = p256();
    static final String VAPID_PUBLIC_KEY = B64.encodeToString(uncompressed((ECPublicKey) VAPID.getPublic()));

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    GeminiClient gemini;

    @MockitoBean
    Track17Client track17;

    @MockitoBean
    CepClient cep;

    @MockitoBean
    GitLabClient gitlab;

    @MockitoBean
    GitHubClient github;

    @MockitoBean
    GoogleCalendarClient calendar;

    @MockitoBean
    DuolingoClient duolingo;

    @MockitoBean
    BcbClient bcb;

    @MockitoBean
    FipeClient fipe;

    /** Real por padrão (bloqueia endereço interno); quem simula a rede usa {@code doThrow}/{@code doAnswer}. */
    @MockitoSpyBean
    SafeHttpClient http;

    @MockitoBean
    PriceReferenceService references;

    @MockitoSpyBean
    LinkPreviewService stores;

    @MockitoBean
    PushGateway pushGateway;

    @MockitoSpyBean
    PushService push;

    @MockitoSpyBean
    ChatStreams streams;

    /** Real por padrão (Google desligado no perfil de teste); o login simulado entra por {@link #fixedAdmin()} ou {@code doReturn}. */
    @MockitoSpyBean
    GoogleTokenVerifier google;

    @DynamicPropertySource
    static void vapid(DynamicPropertyRegistry registry) {
        registry.add("lifepedia.push.public-key", () -> VAPID_PUBLIC_KEY);
        registry.add("lifepedia.push.private-key", () -> B64.encodeToString(fixed(((ECPrivateKey) VAPID.getPrivate()).getS())));
        registry.add("lifepedia.push.subject", () -> "mailto:teste@lifepedia.dev");
    }

    String registerAndGetBearer() {
        return registerAndGetBearer("Teste", newUsername());
    }

    String registerAndGetBearer(String name, String username) {
        MvcTestResult result = mvc.post().uri("/api/auth/register")
                .header("X-Auth-Mode", "token").header(CSRF, "test")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"%s","username":"%s","email":"%s@lifepedia.dev","password":"segredo123","acceptTerms":true}
                        """.formatted(name, username, UUID.randomUUID()))
                .exchange();
        assertThat(result).hasStatus(201);
        return "Bearer " + JsonPath.read(body(result), "$.token");
    }

    /** Admin fixo ({@code lifepedia.admin.email}): entra com Google de e-mail confirmado, o único jeito de virar admin pelo e-mail. */
    String fixedAdmin() {
        String credential = "cred-admin-" + UUID.randomUUID();
        doReturn(new GoogleIdentity("sub-admin-fixo", FIXED_ADMIN_EMAIL, true, "Admin", Instant.now())).when(google).verify(credential);
        MvcTestResult result = mvc.post().uri("/api/auth/google").header("X-Auth-Mode", "token").header(CSRF, "test")
                .contentType(MediaType.APPLICATION_JSON).content("{\"credential\":\"%s\"}".formatted(credential)).exchange();
        assertThat(result).hasStatusOk();
        assertThat(JsonPath.<Boolean>read(body(result), "$.user.admin")).isTrue();
        return "Bearer " + JsonPath.read(body(result), "$.token");
    }

    /** Username único para o teste. */
    static String newUsername() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    String userId(String bearer) {
        return JsonPath.read(body(send("GET", bearer, "/api/users/me", null)), "$.id");
    }

    String categoryId(String bearer, String type, String name) {
        MvcTestResult result = mvc.get().uri("/api/finance/categories/all?type=" + type)
                .header(HttpHeaders.AUTHORIZATION, bearer).exchange();
        assertThat(result).hasStatusOk();
        List<String> ids = JsonPath.read(body(result), "$[?(@.name == '" + name + "')].id");
        assertThat(ids).as("categoria %s/%s", type, name).hasSize(1);
        return ids.getFirst();
    }

    MvcTestResult send(String method, String bearer, String uri, String json) {
        var request = switch (method) {
            case "POST" -> mvc.post().uri(uri);
            case "PUT" -> mvc.put().uri(uri);
            case "DELETE" -> mvc.delete().uri(uri);
            default -> mvc.get().uri(uri);
        };
        request.header(HttpHeaders.AUTHORIZATION, bearer);
        if (json != null) request.contentType(MediaType.APPLICATION_JSON).content(json);
        return request.exchange();
    }

    String post(String bearer, String uri, String json) {
        MvcTestResult result = send("POST", bearer, uri, json);
        assertThat(result).hasStatus(201);
        return body(result);
    }

    /** PUT multipart {@code file} (imagem de grupo ou de perfil). */
    MvcTestResult uploadImage(String bearer, String uri, byte[] bytes) {
        return mvc.perform(MockMvcRequestBuilders.multipart(HttpMethod.PUT, uri)
                .file(new MockMultipartFile("file", "f.png", "image/png", bytes))
                .header(HttpHeaders.AUTHORIZATION, bearer));
    }

    static byte[] png(int side) {
        BufferedImage image = new BufferedImage(side, side, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    /** Chave do arquivo a partir da URL versionada ({@code ...?v=<chave>}). */
    static String imageKey(String imageUrl) {
        return imageUrl.substring(imageUrl.indexOf("?v=") + 3);
    }

    static KeyPair p256() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"));
            return generator.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Ponto P-256 sem compressão (65 bytes), como o navegador manda. */
    static byte[] uncompressed(ECPublicKey key) {
        byte[] out = new byte[65];
        out[0] = 4;
        System.arraycopy(fixed(key.getW().getAffineX()), 0, out, 1, 32);
        System.arraycopy(fixed(key.getW().getAffineY()), 0, out, 33, 32);
        return out;
    }

    /** Inteiro em exatamente 32 bytes. */
    static byte[] fixed(BigInteger value) {
        byte[] raw = value.toByteArray();
        byte[] out = new byte[32];
        int length = Math.min(raw.length, 32);
        System.arraycopy(raw, raw.length - length, out, 32 - length, length);
        return out;
    }

    static String body(MvcTestResult result) {
        try {
            return result.getResponse().getContentAsString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
