package com.lifepedia.api.contest;

import com.lifepedia.api.contest.ContestDtos.AnswerRequest;
import com.lifepedia.api.contest.ContestDtos.AnswerResult;
import com.lifepedia.api.contest.ContestDtos.AttemptDetail;
import com.lifepedia.api.contest.ContestDtos.AttemptRequest;
import com.lifepedia.api.contest.ContestDtos.AttemptSummary;
import com.lifepedia.api.contest.ContestDtos.EssayRequest;
import com.lifepedia.api.contest.ContestDtos.EssayResult;
import com.lifepedia.api.contest.ContestDtos.ItemUpdate;
import com.lifepedia.api.contest.ContestDtos.ItemView;
import com.lifepedia.api.contest.ContestDtos.Mine;
import com.lifepedia.api.contest.ContestDtos.ModelView;
import com.lifepedia.api.contest.ContestDtos.Options;
import com.lifepedia.api.contest.ContestDtos.PlanRequest;
import com.lifepedia.api.contest.ContestDtos.PlanView;
import com.lifepedia.api.contest.ContestDtos.QuestionDetail;
import com.lifepedia.api.contest.ContestDtos.QuestionView;
import com.lifepedia.api.contest.ContestDtos.Reviews;
import com.lifepedia.api.contest.ContestDtos.Stats;
import com.lifepedia.api.contest.ContestDtos.Summary;
import com.lifepedia.api.contest.ContestDtos.TasksCreated;
import com.lifepedia.api.contest.ContestQuestion.Difficulty;
import com.lifepedia.api.contest.ContestQuestion.Kind;
import com.lifepedia.api.contest.ContestQuestion.Origin;
import com.lifepedia.api.contest.ContestService.Filter;
import com.lifepedia.api.shared.CurrentUser;
import com.lifepedia.api.shared.PageResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

import java.util.List;
import java.util.UUID;

/** Concursos de quem estuda: questões, treino, discursivas, simulados, revisão, desempenho e plano. */
@RestController
@RequestMapping("/api/contests")
public class ContestController {

    private final ContestService service;
    private final ContestAttemptService attempts;

    public ContestController(ContestService service, ContestAttemptService attempts) {
        this.service = service;
        this.attempts = attempts;
    }

    @GetMapping("/options")
    public Options options() {
        return service.options();
    }

    @GetMapping("/summary")
    public Summary summary(@AuthenticationPrincipal Jwt jwt) {
        return service.summary(CurrentUser.id(jwt));
    }

    @GetMapping("/questions")
    public PageResponse<QuestionView> questions(@AuthenticationPrincipal Jwt jwt,
                                                @RequestParam(required = false) String discipline,
                                                @RequestParam(required = false) String subject,
                                                @RequestParam(required = false) Difficulty difficulty,
                                                @RequestParam(required = false) Kind kind,
                                                @RequestParam(required = false) Origin origin,
                                                @RequestParam(required = false) String board,
                                                @RequestParam(required = false) Integer year,
                                                @RequestParam(required = false) UUID examId,
                                                @RequestParam(required = false) String q,
                                                @RequestParam(defaultValue = "ALL") Mine mine,
                                                @RequestParam(defaultValue = "false") boolean includeCancelled,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size,
                                                @RequestParam(required = false) String sort) {
        Filter filter = new Filter(discipline, subject, difficulty, kind, origin, board, year, examId, q, mine, includeCancelled, null);
        return service.page(CurrentUser.id(jwt), filter, page, size, sort);
    }

    @GetMapping("/questions/{id}")
    public QuestionDetail question(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                   @RequestParam(defaultValue = "false") boolean reveal) {
        return service.detail(CurrentUser.id(jwt), id, reveal);
    }

    @PostMapping("/questions/{id}/answer")
    public AnswerResult answer(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody AnswerRequest request) {
        return service.answer(CurrentUser.id(jwt), id, request);
    }

    @PostMapping("/questions/{id}/essay")
    public EssayResult essay(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody EssayRequest request) {
        return service.essay(CurrentUser.id(jwt), id, request);
    }

    @GetMapping("/models")
    public List<ModelView> models() {
        return service.models();
    }

    @GetMapping("/attempts")
    public PageResponse<AttemptSummary> attempts(@AuthenticationPrincipal Jwt jwt,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return attempts.page(CurrentUser.id(jwt), page, size);
    }

    @PostMapping("/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptDetail create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AttemptRequest request) {
        return attempts.create(CurrentUser.id(jwt), request);
    }

    @GetMapping("/attempts/{id}")
    public AttemptDetail attempt(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return attempts.detail(CurrentUser.id(jwt), id);
    }

    @PutMapping("/attempts/{id}/items/{itemId}")
    public ItemView updateItem(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID itemId,
                               @Valid @RequestBody ItemUpdate request) {
        return attempts.update(CurrentUser.id(jwt), id, itemId, request);
    }

    @PostMapping("/attempts/{id}/finish")
    public AttemptDetail finish(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return attempts.finish(CurrentUser.id(jwt), id);
    }

    @PostMapping("/attempts/{id}/items/{itemId}/correct")
    public AttemptDetail correct(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @PathVariable UUID itemId) {
        return attempts.correct(CurrentUser.id(jwt), id, itemId);
    }

    @DeleteMapping("/attempts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAttempt(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        attempts.delete(CurrentUser.id(jwt), id);
    }

    @GetMapping("/reviews")
    public Reviews reviews(@AuthenticationPrincipal Jwt jwt) {
        return service.reviews(CurrentUser.id(jwt));
    }

    @GetMapping("/stats")
    public Stats stats(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "30") int days) {
        return service.stats(CurrentUser.id(jwt), days);
    }

    @GetMapping("/plan")
    public ResponseEntity<PlanView> plan(@AuthenticationPrincipal Jwt jwt) {
        PlanView plan = service.plan(CurrentUser.id(jwt));
        return plan == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(plan);
    }

    @PutMapping("/plan")
    public PlanView savePlan(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PlanRequest request) {
        return service.savePlan(CurrentUser.id(jwt), request);
    }

    @DeleteMapping("/plan")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePlan(@AuthenticationPrincipal Jwt jwt) {
        service.deletePlan(CurrentUser.id(jwt));
    }

    @PostMapping("/plan/tasks")
    public TasksCreated planTasks(@AuthenticationPrincipal Jwt jwt) {
        return service.planTasks(CurrentUser.id(jwt));
    }
}
