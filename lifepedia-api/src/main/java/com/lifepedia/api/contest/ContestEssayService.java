package com.lifepedia.api.contest;

import com.lifepedia.api.contest.ContestAiService.Correction;
import com.lifepedia.api.contest.ContestDtos.EssayQuota;
import com.lifepedia.api.contest.ContestQuestion.Kind;
import com.lifepedia.api.contest.ContestSettings.Limits;
import com.lifepedia.api.shared.BusinessException;
import com.lifepedia.api.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Correção da discursiva pela IA com limite por pessoa (dia e 30 dias, do admin); admins não têm limite. */
@Service
public class ContestEssayService {

    private static final int MIN_CHARS = 30;

    private final ContestAiService ai;
    private final ContestEssayRepository essays;
    private final ContestSettings settings;
    private final UserRepository users;
    /** Uma correção por vez por pessoa (o limite é conferido antes de chamar a IA). */
    private final Set<UUID> running = ConcurrentHashMap.newKeySet();
    private final TransactionTemplate transaction;
    private final Clock clock;

    public ContestEssayService(ContestAiService ai, ContestEssayRepository essays, ContestSettings settings, UserRepository users,
                               TransactionTemplate transaction, Clock clock) {
        this.ai = ai;
        this.essays = essays;
        this.settings = settings;
        this.users = users;
        this.transaction = transaction;
        this.clock = clock;
    }

    EssayQuota quota(UUID userId) {
        Limits limits = settings.limits();
        OffsetDateTime now = OffsetDateTime.now(clock);
        return new EssayQuota(ai.enabled(), users.isActiveAdmin(userId),
                essays.countByUserIdAndCreatedAtAfter(userId, now.minusDays(1)), limits.day(),
                essays.countByUserIdAndCreatedAtAfter(userId, now.minusDays(30)), limits.month());
    }

    /**
     * Corrige fora de transação (a IA demora) e grava numa transação curta; {@code after} roda nela com a correção salva
     * (ex.: ligar ao item do simulado).
     */
    ContestEssay correct(UUID userId, ContestQuestion question, String text, Consumer<ContestEssay> after) {
        if (question.getKind() != Kind.ESSAY) throw new BusinessException(HttpStatus.BAD_REQUEST, "Só discursivas são corrigidas pela IA.");
        String clean = text == null ? "" : text.strip();
        if (clean.length() < MIN_CHARS)
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Escreva a resposta antes de pedir a correção.");
        if (!running.add(userId)) throw new BusinessException(HttpStatus.CONFLICT, "Espere a correção anterior terminar.");
        try {
            return run(userId, question, clean, after);
        } finally {
            running.remove(userId);
        }
    }

    private ContestEssay run(UUID userId, ContestQuestion question, String clean, Consumer<ContestEssay> after) {
        EssayQuota quota = quota(userId);
        if (!quota.enabled()) throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "A IA não está ligada neste servidor.");
        if (!quota.unlimited()) {
            if (quota.dayUsed() >= quota.dayLimit()) {
                throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS,
                        "Limite de " + quota.dayLimit() + " correções por dia. Tente amanhã.");
            }
            if (quota.monthUsed() >= quota.monthLimit()) {
                throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS,
                        "Limite de " + quota.monthLimit() + " correções em 30 dias atingido.");
            }
        }
        Correction correction = ai.correct(userId, question, clean);
        return transaction.execute(status -> {
            ContestEssay essay = essays.save(new ContestEssay(userId, question.getId(), clean, correction.score(), question.getMaxPoints(),
                    ai.feedbackJson(correction)));
            if (after != null) after.accept(essay);
            return essay;
        });
    }
}
