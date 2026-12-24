package com.lifepedia.api.contest;

import com.lifepedia.api.contest.ContestQuestion.Difficulty;
import com.lifepedia.api.contest.ContestQuestion.Kind;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Regras puras do Concursos: dificuldade pelo acerto, revisão espaçada, nota do simulado e metas da semana. */
public final class ContestRules {

    /** Respostas (a 1ª de cada pessoa) para a dificuldade passar a seguir o índice de acerto. */
    static final int MIN_ANSWERS = 10;
    /** Dias até a questão errada voltar, por etapa. */
    static final int[] REVIEW_DAYS = {1, 3, 7, 15};

    private ContestRules() {
    }

    /** Bloco do simulado: disciplinas de onde saem as questões, quantas e o mínimo de acertos (se houver). */
    public record Block(String label, List<String> disciplines, int count, Integer minCorrect) {
    }

    /** Regras copiadas para o simulado; {@code warnings} = o que faltou na base ao sortear. */
    public record Rules(List<Block> blocks, int essays, BigDecimal essayPoints, BigDecimal essayMin, Integer minCorrect,
                        List<String> warnings) {
    }

    /** Questão objetiva corrigida: {@code trueFalse} entra na regra de erro anula acerto. */
    public record Graded(String block, boolean trueFalse, boolean answered, boolean correct) {
    }

    public record BlockResult(String label, int total, int answered, int correct, Integer minCorrect, boolean passed) {
    }

    /**
     * Resultado do simulado.
     *
     * @param passed  nulo enquanto falta corrigir discursiva (ou sem regra de aprovação)
     * @param failed  motivos de reprovação, em texto
     */
    public record Result(List<BlockResult> blocks, int total, int answered, int correct, int wrong, BigDecimal objectiveScore,
                         BigDecimal essayScore, BigDecimal essayMax, int essays, int essaysCorrected, BigDecimal score,
                         BigDecimal maxScore, Boolean passed, List<String> failed) {
    }

    /** Dificuldade da questão: a de base até {@link #MIN_ANSWERS} respostas; depois pelo índice de acerto. */
    public static Difficulty difficulty(Difficulty base, int answers, int correct) {
        if (answers < MIN_ANSWERS) return base;
        double rate = (double) correct / answers;
        if (rate >= 0.75) return Difficulty.EASY;
        return rate >= 0.45 ? Difficulty.MEDIUM : Difficulty.HARD;
    }

    /** Próxima etapa da revisão; nulo = sai da fila. Errou volta ao começo. */
    static Integer nextStage(int stage, boolean correct) {
        if (!correct) return 0;
        int next = stage + 1;
        return next >= REVIEW_DAYS.length ? null : next;
    }

    static boolean objective(Kind kind) {
        return kind != Kind.ESSAY;
    }

    /**
     * Nota do simulado. Anulada conta como acerto (já vem {@code correct}); erro em Certo/Errado tira um ponto com {@code penalty}.
     *
     * @param essayMax soma dos pontos das discursivas
     */
    public static Result result(Rules rules, boolean penalty, List<Graded> items, List<BigDecimal> essayScores, int essays,
                                BigDecimal essayMax) {
        Map<String, int[]> byBlock = new LinkedHashMap<>();
        for (Block block : rules.blocks()) byBlock.put(block.label(), new int[3]);
        int answered = 0;
        int correct = 0;
        int wrong = 0;
        int penalties = 0;
        for (Graded item : items) {
            int[] counts = byBlock.computeIfAbsent(item.block(), k -> new int[3]);
            counts[0]++;
            if (!item.answered()) continue;
            counts[1]++;
            answered++;
            if (item.correct()) {
                counts[2]++;
                correct++;
            } else {
                wrong++;
                if (penalty && item.trueFalse()) penalties++;
            }
        }
        List<String> failed = new ArrayList<>();
        List<BlockResult> blocks = new ArrayList<>();
        for (Map.Entry<String, int[]> entry : byBlock.entrySet()) {
            int[] c = entry.getValue();
            Integer min = rules.blocks().stream().filter(b -> b.label().equals(entry.getKey())).map(Block::minCorrect)
                    .filter(m -> m != null).findFirst().orElse(null);
            boolean ok = min == null || c[2] >= min;
            if (!ok) failed.add("Mínimo de " + min + " acertos em " + entry.getKey() + " (fez " + c[2] + ")");
            blocks.add(new BlockResult(entry.getKey(), c[0], c[1], c[2], min, ok));
        }
        if (rules.minCorrect() != null && correct < rules.minCorrect()) {
            failed.add("Mínimo de " + rules.minCorrect() + " acertos nas objetivas (fez " + correct + ")");
        }
        BigDecimal objective = BigDecimal.valueOf(Math.max(0, correct - penalties));
        BigDecimal essayScore = essayScores.stream().reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        boolean pending = essayScores.size() < essays;
        if (!pending && rules.essayMin() != null && essays > 0 && essayScore.compareTo(rules.essayMin()) < 0) {
            failed.add("Mínimo de " + rules.essayMin().stripTrailingZeros().toPlainString() + " pontos nas discursivas");
        }
        boolean hasRule = rules.minCorrect() != null || rules.essayMin() != null
                || rules.blocks().stream().anyMatch(b -> b.minCorrect() != null);
        Boolean passed = !failed.isEmpty() ? Boolean.FALSE : pending || !hasRule ? null : Boolean.TRUE;
        BigDecimal max = BigDecimal.valueOf(items.size()).add(essayMax);
        return new Result(blocks, items.size(), answered, correct, wrong, objective, essayScore, essayMax.setScale(2, RoundingMode.HALF_UP),
                essays,
                essayScores.size(), objective.add(essayScore), max, passed, failed);
    }

    /** Questões da semana por disciplina: meta diária x 7 dividida pelos pesos (cada uma com pelo menos 1). */
    static Map<String, Integer> weekTargets(int dailyGoal, Map<String, Integer> weights) {
        Map<String, Integer> targets = new LinkedHashMap<>();
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        if (total <= 0) return targets;
        for (Map.Entry<String, Integer> entry : weights.entrySet()) {
            targets.put(entry.getKey(), Math.max(1, Math.round(dailyGoal * 7f * entry.getValue() / total)));
        }
        return targets;
    }
}
