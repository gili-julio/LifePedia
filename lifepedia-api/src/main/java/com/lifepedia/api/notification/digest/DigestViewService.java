package com.lifepedia.api.notification.digest;

import com.lifepedia.api.notification.NotificationRepository;
import com.lifepedia.api.notification.NotificationService;
import com.lifepedia.api.notification.NotificationService.DigestView;
import com.lifepedia.api.notification.NotificationType;
import com.lifepedia.api.notification.digest.DigestAudience.Person;
import com.lifepedia.api.notification.digest.DigestDtos.DigestResponse;
import com.lifepedia.api.notification.digest.DigestDtos.Kind;
import com.lifepedia.api.notification.digest.DigestDtos.SectionView;
import com.lifepedia.api.notification.digest.WeekRecapQueries.WeekRecap;
import com.lifepedia.api.shared.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Telas do resumo (só da própria pessoa): o resumo aberto pelo aviso, "hoje" e "esta semana" (estes sem gerar aviso).
 * As partes são refeitas na hora com o mesmo {@link SectionSource#items} do job (uma pessoa, poucas consultas); nada
 * delas é guardado.
 */
@Service
public class DigestViewService {

    private static final Pattern DAY = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    private final NotificationService notifications;
    private final NotificationRepository repository;
    private final List<SectionSource> sources;
    private final WeekRecapQueries recaps;
    private final DigestAudience audience;
    private final Clock clock;

    public DigestViewService(NotificationService notifications, NotificationRepository repository, List<SectionSource> sources,
                             WeekRecapQueries recaps, DigestAudience audience, Clock clock) {
        this.notifications = notifications;
        this.repository = repository;
        this.sources = sources;
        this.recaps = recaps;
        this.audience = audience;
        this.clock = clock;
    }

    /** O dia de hoje no fuso da pessoa, com as partes escolhidas e quantos avisos esperam o próximo resumo. */
    @Transactional(readOnly = true)
    public DigestResponse today(UUID userId) {
        Person person = person(userId);
        LocalDate today = LocalDate.now(clock.withZone(person.zone()));
        DigestRecipient recipient = person.day(today);
        return new DigestResponse(null, Kind.DAY, today, today, null, true, 0, List.of(), sections(recipient), null,
                repository.countPendingDigest(userId), person.homeCard());
    }

    /** A semana a partir de hoje e os 7 dias que passaram (prévia do resumo da semana). */
    @Transactional(readOnly = true)
    public DigestResponse week(UUID userId) {
        Person person = person(userId);
        LocalDate today = LocalDate.now(clock.withZone(person.zone()));
        DigestRecipient recipient = person.week(today);
        return new DigestResponse(null, Kind.WEEK, today, recipient.window().to(), null, true, 0, List.of(),
                sections(recipient), recap(person, today), 0, person.homeCard());
    }

    /** Resumo do aviso {@code id}; 404 se não for um resumo da pessoa. */
    @Transactional(readOnly = true)
    public DigestResponse digest(UUID userId, UUID id) {
        DigestView view = notifications.digest(userId, id);
        Person person = person(userId);
        LocalDate day = day(view, person);
        boolean week = view.type() == NotificationType.WEEKLY_DIGEST;
        DigestRecipient recipient = week ? person.week(day) : person.day(day);
        return new DigestResponse(view.id(), week ? Kind.WEEK : Kind.DAY, day, recipient.window().to(), view.createdAt(),
                view.read(), view.count(), view.groups(), sections(recipient), week ? recap(person, day) : null, 0,
                person.homeCard());
    }

    private Person person(UUID userId) {
        Person person = audience.load(List.of(userId)).get(userId);
        if (person == null) throw new NotFoundException("Resumo não encontrado.");
        return person;
    }

    private List<SectionView> sections(DigestRecipient recipient) {
        Map<DigestSection, List<DigestItem>> bySection = new EnumMap<>(DigestSection.class);
        for (SectionSource source : sources) {
            for (DigestItem item : source.items(List.of(recipient)).getOrDefault(recipient.userId(), List.of())) {
                bySection.computeIfAbsent(item.section(), k -> new ArrayList<>()).add(item);
            }
        }
        List<SectionView> result = new ArrayList<>();
        bySection.forEach((section, items) -> {
            items.sort(DigestItem.ORDER);
            result.add(new SectionView(section, items.size(), List.copyOf(items.subList(0, Math.min(items.size(),
                    DigestDtos.MAX_ITEMS)))));
        });
        return result;
    }

    private WeekRecap recap(Person person, LocalDate from) {
        return recaps.recap(List.of(person.week(from.minusDays(7)))).get(person.userId());
    }

    /** Dia gravado no aviso (avisos antigos sem ele: o dia da criação no fuso da pessoa). */
    private static LocalDate day(DigestView view, Person person) {
        String day = view.data().get("day");
        if (day != null && DAY.matcher(day).matches()) return LocalDate.parse(day);
        return view.createdAt().atZoneSameInstant(person.zone()).toLocalDate();
    }
}
