package com.lifepedia.api.attendance;

import com.lifepedia.api.attendance.AttendanceDtos.CommitmentRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** O que outros módulos (ex.: notas) leem dos compromissos da pessoa. */
@Service
public class CommitmentLinks {

    private final CommitmentRepository commitments;
    private final AttendanceService attendance;

    public CommitmentLinks(CommitmentRepository commitments, AttendanceService attendance) {
        this.commitments = commitments;
        this.attendance = attendance;
    }

    public record LinkedCommitment(UUID id, String name) {
    }

    /** Dias (1 = segunda), horário e período do compromisso; {@code endDate} nulo = sem fim. */
    public record Slot(UUID id, String name, List<Integer> weekdays, LocalTime time, int durationMinutes, LocalDate startDate,
                       LocalDate endDate) {
    }

    /** Contagem do compromisso; {@code remaining} = faltas que ainda cabem (negativo = passou). */
    public record CommitmentCount(UUID id, String name, int presences, int absences, int remaining) {
    }

    @Transactional(readOnly = true)
    public Optional<LinkedCommitment> personal(UUID userId, UUID commitmentId) {
        return commitments.findByIdAndUserId(commitmentId, userId).map(CommitmentLinks::linked);
    }

    @Transactional(readOnly = true)
    public Map<UUID, LinkedCommitment> personal(UUID userId, Collection<UUID> ids) {
        return commitments.findAllById(ids).stream().filter(c -> userId.equals(c.getUserId()))
                .collect(Collectors.toMap(Commitment::getId, CommitmentLinks::linked));
    }

    /** Todos os compromissos da pessoa, por nome. */
    @Transactional(readOnly = true)
    public List<LinkedCommitment> all(UUID userId) {
        return commitments.findByUserIdOrderByNameAsc(userId).stream().map(CommitmentLinks::linked).toList();
    }

    /** Horários de todos os compromissos da pessoa (ex.: para avisar choque com uma aula nova). */
    @Transactional(readOnly = true)
    public List<Slot> slots(UUID userId) {
        return commitments.findByUserIdOrderByNameAsc(userId).stream().map(c -> new Slot(c.getId(), c.getName(), c.getWeekdays(),
                c.getStartTime(), c.getDurationMinutes(), c.getStartDate(), c.getEndDate())).toList();
    }

    /** Compromisso pessoal novo (ex.: aula de uma matéria da Escola), com as mesmas regras da tela da Frequência. */
    @Transactional
    public UUID create(UUID userId, String name, String color, List<Integer> weekdays, LocalTime time, int durationMinutes,
                       LocalDate startDate, LocalDate endDate, int maxAbsences) {
        return attendance.create(userId, new CommitmentRequest(name, color, weekdays, time, durationMinutes, startDate, endDate,
                maxAbsences, null)).id();
    }

    /** Contagem de cada compromisso da pessoa, como na tela da Frequência. */
    @Transactional(readOnly = true)
    public Map<UUID, CommitmentCount> counts(UUID userId) {
        return attendance.list(userId).stream().collect(Collectors.toMap(c -> c.id(),
                c -> new CommitmentCount(c.id(), c.name(), c.stats().presences(), c.stats().absences(), c.stats().remaining())));
    }

    private static LinkedCommitment linked(Commitment commitment) {
        return new LinkedCommitment(commitment.getId(), commitment.getName());
    }
}
