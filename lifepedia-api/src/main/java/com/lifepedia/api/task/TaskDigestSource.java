package com.lifepedia.api.task;

import com.lifepedia.api.notification.digest.DigestItem;
import com.lifepedia.api.notification.digest.DigestItem.Kind;
import com.lifepedia.api.notification.digest.DigestRecipient;
import com.lifepedia.api.notification.digest.DigestSection;
import com.lifepedia.api.notification.digest.SectionSource;
import com.lifepedia.api.task.TaskAgendaService.Pending;
import com.lifepedia.api.user.AppModule;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Resumo: tarefas e hábitos pendentes do período (pessoais e as de grupo em que a pessoa é responsável, como na agenda
 * pessoal). No resumo da semana só entram as tarefas com horário (compromissos), sem hábitos. Uma consulta de tarefas por
 * período distinto (na prática um ou dois dias, pelos fusos) para todas as pessoas.
 */
@Component
public class TaskDigestSource extends SectionSource {

    private final TaskRepository tasks;
    private final TaskAgendaService agenda;

    public TaskDigestSource(TaskRepository tasks, TaskAgendaService agenda) {
        this.tasks = tasks;
        this.agenda = agenda;
    }

    @Override
    public Set<DigestSection> sections() {
        return EnumSet.of(DigestSection.TASKS, DigestSection.HABITS);
    }

    @Override
    protected Map<UUID, List<DigestItem>> load(Collection<DigestRecipient> recipients) {
        Map<List<LocalDate>, List<DigestRecipient>> byWindow = recipients.stream().collect(Collectors.groupingBy(
                r -> List.of(r.window().from(), r.window().to()), LinkedHashMap::new, Collectors.toList()));
        Map<UUID, List<DigestItem>> result = new HashMap<>();
        byWindow.forEach((range, people) -> {
            Map<UUID, DigestRecipient> byUser = people.stream().collect(Collectors.toMap(DigestRecipient::userId, r -> r));
            List<Task> found = tasks.digestAgenda(byUser.keySet(), range.get(0), range.get(1));
            for (Pending p : agenda.pending(found, range.get(0), range.get(1))) {
                Task task = p.task();
                List<UUID> who = task.getGroupId() == null ? List.of(task.getUserId()) : p.assignees();
                for (UUID userId : who) {
                    DigestRecipient recipient = byUser.get(userId);
                    if (recipient == null) continue;
                    boolean week = recipient.window().week();
                    if (week && (task.isHabit() || p.time() == null)) continue;
                    DigestSection section = task.isHabit() ? DigestSection.HABITS : DigestSection.TASKS;
                    result.computeIfAbsent(userId, k -> new ArrayList<>()).add(new DigestItem(section, AppModule.TASKS,
                            task.isHabit() ? Kind.HABIT : Kind.TASK, task.getId(), task.getGroupId(), p.title(), p.shown(),
                            p.time(), null, null));
                }
            }
        });
        return result;
    }
}
