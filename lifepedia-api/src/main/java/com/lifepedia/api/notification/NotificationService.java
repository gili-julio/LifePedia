package com.lifepedia.api.notification;

import com.lifepedia.api.group.UserGroup;
import com.lifepedia.api.group.UserGroupRepository;
import com.lifepedia.api.notification.NotificationPolicy.Delivery;
import com.lifepedia.api.notification.NotificationPolicy.Route;
import com.lifepedia.api.notification.push.PushMessage;
import com.lifepedia.api.notification.push.PushService;
import com.lifepedia.api.notification.push.PushTexts;
import com.lifepedia.api.shared.BusinessException;
import com.lifepedia.api.shared.NotFoundException;
import com.lifepedia.api.shared.PageResponse;
import com.lifepedia.api.user.AppModule;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private static final TypeReference<Map<String, String>> DATA = new TypeReference<>() {
    };

    private final NotificationRepository repository;
    private final UserGroupRepository groups;
    private final JsonMapper json;
    private final PushService push;
    private final NotificationPolicy policy;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, UserGroupRepository groups, JsonMapper json, PushService push,
                               NotificationPolicy policy, Clock clock) {
        this.repository = repository;
        this.groups = groups;
        this.json = json;
        this.push = push;
        this.policy = policy;
        this.clock = clock;
    }

    /** Cria uma notificação para {@code userId} conforme as preferências dela. @param data parâmetros do texto (só strings) */
    @Transactional
    public void notify(UUID userId, NotificationType type, UUID actorId, UUID groupId, Map<String, String> data) {
        send(List.of(userId), type, actorId, groupId, data, clock.instant());
    }

    /** A mesma notificação para várias pessoas (aviso da administração, lembrete do veículo). */
    @Transactional
    public void notifyAll(Collection<UUID> userIds, NotificationType type, UUID actorId, Map<String, String> data) {
        send(userIds, type, actorId, null, data, clock.instant());
    }

    /**
     * Grava o aviso de cada pessoa pela rota dela ({@link NotificationPolicy}) e manda o push depois do commit só para
     * quem recebe na hora.
     *
     * @param now momento do envio (os testes passam um fixo para conferir o silêncio)
     */
    @Transactional
    public void send(Collection<UUID> userIds, NotificationType type, UUID actorId, UUID groupId, Map<String, String> data,
                     Instant now) {
        List<UUID> ids = List.copyOf(new LinkedHashSet<>(userIds));
        if (ids.isEmpty()) return;
        String payload = json.writeValueAsString(data);
        Map<UUID, Route> routes = policy.route(ids, type, now);
        List<Notification> rows = new ArrayList<>();
        List<UUID> pushNow = new ArrayList<>();
        for (UUID id : ids) {
            Route route = routes.get(id);
            if (route.delivery() == Delivery.SKIP) continue;
            Notification n = new Notification(id, type, actorId, groupId, payload);
            if (route.delivery() == Delivery.DIGEST) n.keepForDigest();
            else if (route.delivery() == Delivery.HELD) n.holdUntil(route.heldUntil().atOffset(ZoneOffset.UTC));
            else pushNow.add(id);
            rows.add(n);
        }
        repository.saveAll(rows);
        if (!pushNow.isEmpty()) push.send(pushNow, PushTexts.of(type, data, groupId));
    }

    /**
     * Um resumo (do dia ou da semana) por pessoa (dados próprios de cada uma), em lote; respeita o silêncio.
     *
     * @param type {@link NotificationType#DAILY_DIGEST} ou {@link NotificationType#WEEKLY_DIGEST}
     * @return id do resumo criado para cada pessoa
     */
    @Transactional
    public Map<UUID, UUID> sendDigests(NotificationType type, Map<UUID, Map<String, String>> dataByUser, Instant now) {
        if (!type.digest()) throw new IllegalArgumentException("Tipo não é resumo: " + type);
        Map<UUID, Route> routes = policy.route(dataByUser.keySet(), type, now);
        Map<UUID, Notification> rows = new LinkedHashMap<>();
        dataByUser.forEach((userId, data) -> {
            Notification n = new Notification(userId, type, null, null, json.writeValueAsString(data));
            Route route = routes.get(userId);
            if (route.delivery() == Delivery.HELD) n.holdUntil(route.heldUntil().atOffset(ZoneOffset.UTC));
            rows.put(userId, n);
        });
        repository.saveAll(rows.values());
        Map<UUID, UUID> ids = new LinkedHashMap<>();
        Map<UUID, PushMessage> messages = new LinkedHashMap<>();
        rows.forEach((userId, n) -> {
            ids.put(userId, n.getId());
            if (n.getHeldUntil() == null) messages.put(userId, PushTexts.digest(type, n.getId(), dataByUser.get(userId)));
        });
        push.sendEach(messages);
        return ids;
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> page(UUID userId, int page, int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Paginação inválida.");
        }
        return PageResponse.of(repository.findVisible(userId, now(), PageRequest.of(page, size)), this::responses);
    }

    /**
     * Avisos que entraram no resumo {@code id} (do dia ou da semana), agrupados por módulo (ordem do enum); 404 se não for
     * um resumo da pessoa.
     */
    @Transactional(readOnly = true)
    public DigestView digest(UUID userId, UUID id) {
        Notification digest = repository.findByIdAndUserId(id, userId)
                .filter(n -> n.getType().digest())
                .orElseThrow(() -> new NotFoundException("Resumo não encontrado."));
        List<Notification> items = repository.findByDigestIdAndUserIdOrderByCreatedAtDesc(id, userId);
        Map<AppModule, List<NotificationResponse>> byModule = new TreeMap<>(Comparator.nullsLast(Comparator.naturalOrder()));
        List<NotificationResponse> responses = responses(items);
        for (int i = 0; i < items.size(); i++) {
            byModule.computeIfAbsent(items.get(i).getType().module(), m -> new ArrayList<>()).add(responses.get(i));
        }
        return new DigestView(digest.getId(), digest.getType(), json.readValue(digest.getData(), DATA), digest.getCreatedAt(),
                items.size(), digest.getReadAt() != null,
                byModule.entrySet().stream().map(e -> new DigestGroup(e.getKey(), e.getValue())).toList());
    }

    @Transactional(readOnly = true)
    public long unreadCount(UUID userId) {
        return repository.countVisibleUnread(userId, now());
    }

    @Transactional
    public void markRead(UUID userId, UUID id) {
        repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Notificação não encontrada."))
                .markRead();
    }

    @Transactional
    public void markAllRead(UUID userId) {
        repository.markAllRead(userId, now());
    }

    /**
     * @param imageUrl imagem do grupo, se houver
     * @param held     guardada no horário de silêncio (o app não mostra aviso na tela ao aparecer)
     */
    public record NotificationResponse(UUID id, NotificationType type, Map<String, String> data, UUID groupId,
                                       String imageUrl, boolean read, boolean held, OffsetDateTime createdAt) {
    }

    /**
     * Aviso do resumo aberto, com os avisos guardados que entraram nele; as partes calculadas na hora (agenda, contas...)
     * são montadas em {@code notification.digest.DigestViewService}.
     *
     * @param data   dados gravados no aviso (dia, contagens)
     * @param count  avisos guardados no resumo
     * @param groups avisos por módulo
     */
    public record DigestView(UUID id, NotificationType type, Map<String, String> data, OffsetDateTime createdAt, int count,
                             boolean read, List<DigestGroup> groups) {
    }

    /** @param module módulo dos avisos */
    public record DigestGroup(AppModule module, List<NotificationResponse> items) {
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }

    private List<NotificationResponse> responses(List<Notification> items) {
        Map<UUID, UserGroup> byId = groups.findAllById(items.stream().map(Notification::getGroupId)
                        .filter(Objects::nonNull).distinct().toList()).stream()
                .collect(Collectors.toMap(UserGroup::getId, Function.identity()));
        return items.stream().map(n -> {
            UserGroup group = n.getGroupId() == null ? null : byId.get(n.getGroupId());
            return new NotificationResponse(n.getId(), n.getType(), json.readValue(n.getData(), DATA),
                    n.getGroupId(), group == null ? null : group.imageUrl(), n.getReadAt() != null, n.getHeldUntil() != null,
                    n.getCreatedAt());
        }).toList();
    }
}
