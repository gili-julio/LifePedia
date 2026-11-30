package com.lifepedia.api.school;

import com.lifepedia.api.attendance.CommitmentLinks;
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
import com.lifepedia.api.school.SchoolEnrollment.Scale;
import com.lifepedia.api.task.TaskLinks;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Aplica o que a pessoa marcou na prévia da tela inicial do SIGAA (lida no navegador): dados e índices do vínculo, sala e
 * horário das turmas (com o compromisso da Frequência, se pedido), atividades como provas e trabalhos e as novidades.
 */
@Service
public class SchoolHomeService {

    static final int MAX_NEWS = 10;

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

    /** Casa turmas e atividades com as matérias do semestre pelo nome; {@code dryRun} só diz o que casaria. */
    @Transactional
    public HomeImportResult importHome(UUID userId, UUID enrollmentId, HomeImportRequest request) {
        SchoolEnrollment enrollment = school.findEnrollment(userId, enrollmentId);
        boolean dryRun = Boolean.TRUE.equals(request.dryRun());
        Map<String, SchoolCourse> byName = byName(courses.findByEnrollmentId(enrollmentId), request.period());
        if (!dryRun) applyEnrollment(enrollment, request.enrollment(), request.official());

        List<ClassMatch> classes = new ArrayList<>();
        Set<String> classNames = new HashSet<>();
        int coursesCreated = 0;
        int commitmentsCreated = 0;
        for (HomeClass item : list(request.classes())) {
            String key = SchoolService.normalize(item.name());
            if (!classNames.add(key)) continue;
            SchoolCourse course = byName.get(key);
            boolean existed = course != null;
            boolean hadCommitment = existed && course.getCommitmentId() != null;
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
            classes.add(new ClassMatch(item.name().trim(), course == null ? null : course.getId(), hadCommitment, created));
        }

        List<ActivityMatch> activities = new ArrayList<>();
        int created = 0;
        int updated = 0;
        for (HomeActivity item : list(request.activities())) {
            String key = SchoolService.normalize(item.courseName());
            SchoolCourse course = byName.get(key);
            String title = item.title().trim();
            if (course == null) {
                boolean fromClasses = classNames.contains(key);
                if (fromClasses) created++;
                activities.add(new ActivityMatch(item.courseName(), title, fromClasses, false, false));
                continue;
            }
            Optional<SchoolAssessment> same = assessments.findByCourseId(course.getId()).stream()
                    .filter(a -> SchoolService.normalize(a.getTitle()).equals(SchoolService.normalize(title))).findFirst();
            boolean taskCreated = false;
            if (same.isPresent()) {
                updated++;
                if (!dryRun) update(userId, course, same.get(), item, request.reminderMinutes());
            } else {
                created++;
                if (!dryRun) taskCreated = create(userId, course, item, request.reminderMinutes());
            }
            activities.add(new ActivityMatch(item.courseName(), title, true, same.isPresent(), taskCreated));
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
        }
        return new HomeImportResult(classes, activities, newsAdded, coursesCreated, created, updated, commitmentsCreated);
    }

    private void applyEnrollment(SchoolEnrollment enrollment, HomeEnrollment data, Official official) {
        if (data != null) {
            if (SchoolService.blankToNull(data.course()) != null) enrollment.setCourse(data.course().trim());
            if (SchoolService.blankToNull(data.startPeriod()) != null) enrollment.setStartPeriod(data.startPeriod());
            if (SchoolService.blankToNull(data.advisor()) != null) enrollment.setAdvisor(data.advisor().trim());
        }
        if (official != null) {
            enrollment.setOfficial(json.writeValueAsString(new Official(official.indices(), official.pendingMandatory(),
                    official.pendingOptional(), official.pendingComplementary(), official.totalRequired(), official.percent(),
                    LocalDate.now(clock))));
        }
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
        if (!Boolean.TRUE.equals(item.createTask())) return false;
        tasks.createPersonal(userId, SchoolAssessmentService.taskTitle(course, assessment), null, item.dueDate(), item.dueTime(),
                reminderMinutes, SchoolAssessmentService.label(course), SchoolAssessmentService.TASK_COLOR)
                .ifPresent(assessment::setTaskId);
        return assessment.getTaskId() != null;
    }

    /** Mesma atividade de novo: só prazo e tipo mudam (nota, peso e unidade ficam); a tarefa ligada acompanha. */
    private void update(UUID userId, SchoolCourse course, SchoolAssessment assessment, HomeActivity item, Integer reminderMinutes) {
        assessment.set(assessment.getTitle(), item.kind(), item.dueDate(), item.dueTime(), assessment.getUnit(), assessment.getWeight(),
                assessment.getGrade());
        if (assessment.getTaskId() != null) {
            tasks.reschedulePersonal(userId, assessment.getTaskId(), SchoolAssessmentService.taskTitle(course, assessment),
                    item.dueDate(), item.dueTime(), reminderMinutes);
        }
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
