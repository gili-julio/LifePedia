package com.lifepedia.api.school;

import com.lifepedia.api.attendance.CommitmentLinks;
import com.lifepedia.api.attendance.CommitmentLinks.Slot;
import com.lifepedia.api.school.SchoolCourse.Category;
import com.lifepedia.api.school.SchoolCourse.Status;
import com.lifepedia.api.school.SchoolDtos.ActivityMatch;
import com.lifepedia.api.school.SchoolDtos.ClassMatch;
import com.lifepedia.api.school.SchoolDtos.HomeActivity;
import com.lifepedia.api.school.SchoolDtos.HomeClass;
import com.lifepedia.api.school.SchoolDtos.HomeEnrollment;
import com.lifepedia.api.school.SchoolDtos.HomeImportRequest;
import com.lifepedia.api.school.SchoolDtos.HomeImportResult;
import com.lifepedia.api.school.SchoolDtos.HomeMeeting;
import com.lifepedia.api.school.SchoolDtos.HomeNews;
import com.lifepedia.api.school.SchoolDtos.News;
import com.lifepedia.api.school.SchoolDtos.Official;
import com.lifepedia.api.school.SchoolDtos.OfficialPoint;
import com.lifepedia.api.school.SchoolEnrollment.Scale;
import com.lifepedia.api.task.TaskLinks;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Aplica o que a pessoa marcou na prévia da tela inicial do SIGAA (lida no navegador): dados e índices do vínculo (com o
 * histórico das leituras), sala e horário das turmas (com o compromisso da Frequência, se pedido, e o aviso de choque de
 * horário), atividades como provas e trabalhos e as novidades.
 */
@Service
public class SchoolHomeService {

    static final int MAX_NEWS = 10;
    static final int MAX_HISTORY = 100;

    private final SchoolService school;
    private final SchoolCourseRepository courses;
    private final SchoolAssessmentRepository assessments;
    private final CommitmentLinks commitments;
    private final TaskLinks tasks;
    private final JsonMapper json;
    private final Clock clock;

    public SchoolHomeService(SchoolService school, SchoolCourseRepository courses, SchoolAssessmentRepository assessments,
                             CommitmentLinks commitments, TaskLinks tasks, JsonMapper json, Clock clock) {
        this.school = school;
        this.courses = courses;
        this.assessments = assessments;
        this.commitments = commitments;
        this.tasks = tasks;
        this.json = json;
        this.clock = clock;
    }

    /** Casa turmas e atividades com as matérias do semestre pelo nome (ou pela escolhida); {@code dryRun} só diz o que casaria. */
    @Transactional
    public HomeImportResult importHome(UUID userId, UUID enrollmentId, HomeImportRequest request) {
        SchoolEnrollment enrollment = school.findEnrollment(userId, enrollmentId);
        boolean dryRun = Boolean.TRUE.equals(request.dryRun());
        List<SchoolCourse> mine = courses.findByEnrollmentId(enrollmentId);
        Map<UUID, SchoolCourse> byId = mine.stream().collect(Collectors.toMap(SchoolCourse::getId, Function.identity()));
        Map<String, SchoolCourse> byName = byName(mine, request.period());
        if (!dryRun) {
            applyEnrollment(enrollment, request.enrollment(), request.official());
            enrollment.setSigaaReadAt(OffsetDateTime.now(clock));
        }

        List<HomeClass> classList = list(request.classes());
        List<Slot> slots = classList.stream().anyMatch(c -> c.meeting() != null) ? commitments.slots(userId) : List.of();
        List<ClassMatch> classes = new ArrayList<>();
        Set<String> classNames = new HashSet<>();
        int coursesCreated = 0;
        int commitmentsCreated = 0;
        for (HomeClass item : classList) {
            String key = SchoolService.normalize(item.name());
            if (!classNames.add(key)) continue;
            SchoolCourse course = byName.get(key);
            boolean existed = course != null;
            UUID linked = existed ? course.getCommitmentId() : null;
            List<String> conflicts = conflicts(item, classList, slots, linked);
            if (!existed) {
                coursesCreated++;
                if (!dryRun) {
                    course = newCourse(userId, enrollment, request.period(), item.name().trim());
                    byName.put(key, course);
                }
            }
            boolean created = false;
            if (!dryRun) {
                if (SchoolService.blankToNull(item.room()) != null) course.setRoom(item.room().trim());
                if (SchoolService.blankToNull(item.schedule()) != null) course.setSchedule(item.schedule().trim());
                if (Boolean.TRUE.equals(item.createCommitment()) && item.meeting() != null && course.getCommitmentId() == null) {
                    course.setCommitmentId(createCommitment(userId, enrollment, course, item.meeting()));
                    created = true;
                    commitmentsCreated++;
                }
            }
            classes.add(new ClassMatch(item.name().trim(), course == null ? null : course.getId(), linked != null, created, conflicts));
        }

        List<ActivityMatch> activities = new ArrayList<>();
        int created = 0;
        int updated = 0;
        for (HomeActivity item : list(request.activities())) {
            String key = SchoolService.normalize(item.courseName());
            SchoolCourse course = item.courseId() != null ? byId.get(item.courseId()) : byName.get(key);
            String title = item.title().trim();
            Integer reminder = item.reminderMinutes() != null ? item.reminderMinutes() : request.reminderMinutes();
            if (course == null) {
                boolean fromClasses = item.courseId() == null && classNames.contains(key);
                if (fromClasses) created++;
                activities.add(new ActivityMatch(item.courseName(), title, fromClasses, false, false, false));
                continue;
            }
            Optional<SchoolAssessment> same = assessments.findByCourseId(course.getId()).stream()
                    .filter(a -> SchoolService.normalize(a.getTitle()).equals(SchoolService.normalize(title))).findFirst();
            boolean taskCreated = false;
            if (same.isPresent()) {
                updated++;
                if (!dryRun) taskCreated = update(userId, course, same.get(), item, reminder);
            } else {
                created++;
                if (!dryRun) taskCreated = create(userId, course, item, reminder);
            }
            boolean hasTask = same.isPresent() && same.get().getTaskId() != null && !taskCreated;
            activities.add(new ActivityMatch(item.courseName(), title, true, same.isPresent(), hasTask, taskCreated));
        }

        int newsAdded = 0;
        for (HomeNews item : list(request.news())) {
            SchoolCourse course = byName.get(SchoolService.normalize(item.courseName()));
            if (course == null) continue;
            List<News> current = new ArrayList<>(school.news(course));
            News news = new News(item.date(), item.text().trim());
            if (current.contains(news)) continue;
            newsAdded++;
            if (dryRun) continue;
            current.add(news);
            current.sort(Comparator.comparing(News::date, Comparator.nullsLast(Comparator.reverseOrder())));
            course.setNews(json.writeValueAsString(current.subList(0, Math.min(MAX_NEWS, current.size()))));
            course.setNewsUnread(true);
        }
        return new HomeImportResult(classes, activities, newsAdded, coursesCreated, created, updated, commitmentsCreated);
    }

    private void applyEnrollment(SchoolEnrollment enrollment, HomeEnrollment data, Official official) {
        if (data != null) {
            if (SchoolService.blankToNull(data.course()) != null) enrollment.setCourse(data.course().trim());
            if (SchoolService.blankToNull(data.startPeriod()) != null) enrollment.setStartPeriod(data.startPeriod());
            if (SchoolService.blankToNull(data.advisor()) != null) enrollment.setAdvisor(data.advisor().trim());
        }
        if (official == null) return;
        LocalDate today = LocalDate.now(clock);
        enrollment.setOfficial(json.writeValueAsString(new Official(official.indices(), official.pendingMandatory(),
                official.pendingOptional(), official.pendingComplementary(), official.totalRequired(), official.percent(), today)));
        List<OfficialPoint> history = new ArrayList<>(school.history(enrollment).stream().filter(p -> !today.equals(p.readOn())).toList());
        history.add(new OfficialPoint(today, official.indices() == null ? Map.of() : official.indices(), official.percent()));
        history.sort(Comparator.comparing(OfficialPoint::readOn, Comparator.nullsFirst(Comparator.naturalOrder())));
        enrollment.setOfficialHistory(json.writeValueAsString(history.subList(Math.max(0, history.size() - MAX_HISTORY), history.size())));
    }

    private SchoolCourse newCourse(UUID userId, SchoolEnrollment enrollment, String period, String name) {
        SchoolCourse course = new SchoolCourse(userId, enrollment.getId());
        course.setBasics(period, null, name, null, null, Category.MANDATORY, Status.MATR);
        if (enrollment.getScale() == Scale.NUMERIC) course.setGrades(school.defaultUnits(), null, null);
        return courses.save(course);
    }

    /** Faltas que cabem: os encontros do período vezes a parte que pode faltar (100% menos a frequência mínima). */
    private UUID createCommitment(UUID userId, SchoolEnrollment enrollment, SchoolCourse course, HomeMeeting meeting) {
        int meetings = 0;
        if (meeting.endDate() != null) {
            for (LocalDate day = meeting.startDate(); !day.isAfter(meeting.endDate()); day = day.plusDays(1)) {
                if (meeting.weekdays().contains(day.getDayOfWeek().getValue())) meetings++;
            }
        }
        int maxAbsences = meetings * (100 - enrollment.getMinAttendance()) / 100;
        String name = course.getCode() == null ? course.getName() : course.getCode() + " - " + course.getName();
        return commitments.create(userId, name.length() <= 120 ? name : name.substring(0, 120), enrollment.getColor(),
                meeting.weekdays().stream().distinct().sorted().toList(), meeting.time(), meeting.durationMinutes(), meeting.startDate(),
                meeting.endDate(), Math.min(maxAbsences, 999));
    }

    private boolean create(UUID userId, SchoolCourse course, HomeActivity item, Integer reminderMinutes) {
        SchoolAssessment assessment = new SchoolAssessment(course.getId(), userId);
        assessment.set(item.title().trim(), item.kind(), item.dueDate(), item.dueTime(), null, BigDecimal.ONE, null);
        assessment.markFromSigaa();
        assessments.save(assessment);
        return Boolean.TRUE.equals(item.createTask()) && addTask(userId, course, assessment, reminderMinutes);
    }

    /**
     * Mesma atividade de novo: só prazo e tipo mudam (nota, peso e unidade ficam); a tarefa ligada acompanha sem mudar o lembrete,
     * e a que ficou sem tarefa ganha uma se pedido.
     */
    private boolean update(UUID userId, SchoolCourse course, SchoolAssessment assessment, HomeActivity item, Integer reminderMinutes) {
        assessment.set(assessment.getTitle(), item.kind(), item.dueDate(), item.dueTime(), assessment.getUnit(), assessment.getWeight(),
                assessment.getGrade());
        if (assessment.getTaskId() != null) {
            tasks.movePersonal(userId, assessment.getTaskId(), SchoolAssessmentService.taskTitle(course, assessment), item.dueDate(),
                    item.dueTime());
            return false;
        }
        return Boolean.TRUE.equals(item.createTask()) && assessment.getDoneAt() == null
                && addTask(userId, course, assessment, reminderMinutes);
    }

    private boolean addTask(UUID userId, SchoolCourse course, SchoolAssessment assessment, Integer reminderMinutes) {
        tasks.createPersonal(userId, SchoolAssessmentService.taskTitle(course, assessment), null, assessment.getDueDate(),
                assessment.getDueTime(), reminderMinutes, SchoolAssessmentService.label(course), SchoolAssessmentService.TASK_COLOR)
                .ifPresent(assessment::setTaskId);
        return assessment.getTaskId() != null;
    }

    /** Compromissos da Frequência (menos o já ligado à matéria) e outras turmas da lista que caem no mesmo horário. */
    private static List<String> conflicts(HomeClass item, List<HomeClass> all, List<Slot> slots, UUID linked) {
        HomeMeeting meeting = item.meeting();
        if (meeting == null) return List.of();
        List<String> names = new ArrayList<>();
        for (Slot slot : slots) {
            if (slot.id().equals(linked)) continue;
            if (overlaps(meeting, slot.weekdays(), slot.time(), slot.durationMinutes(), slot.startDate(), slot.endDate())) {
                names.add(slot.name());
            }
        }
        for (HomeClass other : all) {
            HomeMeeting m = other.meeting();
            if (other == item || m == null || SchoolService.normalize(other.name()).equals(SchoolService.normalize(item.name()))) continue;
            if (overlaps(meeting, m.weekdays(), m.time(), m.durationMinutes(), m.startDate(), m.endDate())) names.add(other.name().trim());
        }
        return names.stream().filter(Objects::nonNull).distinct().toList();
    }

    private static boolean overlaps(HomeMeeting a, List<Integer> weekdays, LocalTime time, int durationMinutes, LocalDate startDate,
                                    LocalDate endDate) {
        if (a.weekdays().stream().noneMatch(weekdays::contains)) return false;
        if (a.endDate() != null && startDate != null && a.endDate().isBefore(startDate)) return false;
        if (endDate != null && endDate.isBefore(a.startDate())) return false;
        int startA = a.time().toSecondOfDay() / 60;
        int startB = time.toSecondOfDay() / 60;
        return startA < startB + durationMinutes && startB < startA + a.durationMinutes();
    }

    /** Matérias pelo nome: as do semestre primeiro, depois as em andamento de outro semestre. */
    private static Map<String, SchoolCourse> byName(List<SchoolCourse> list, String period) {
        Map<String, SchoolCourse> map = new HashMap<>();
        list.stream().filter(c -> period.equals(c.getPeriod()))
                .forEach(c -> map.putIfAbsent(SchoolService.normalize(c.getName()), c));
        list.stream().filter(c -> c.getStatus().ongoing()).forEach(c -> map.putIfAbsent(SchoolService.normalize(c.getName()), c));
        return map;
    }

    private static <T> List<T> list(List<T> value) {
        return value == null ? List.of() : value;
    }
}
