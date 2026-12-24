package com.lifepedia.api.contest;

import com.lifepedia.api.contest.ContestQuestion.Difficulty;
import com.lifepedia.api.contest.ContestRules.Block;
import com.lifepedia.api.contest.ContestRules.Graded;
import com.lifepedia.api.contest.ContestRules.Result;
import com.lifepedia.api.contest.ContestRules.Rules;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ContestRulesTest {

    @Test
    void difficultyFollowsTheHitRateAfterEnoughAnswers() {
        assertThat(ContestRules.difficulty(Difficulty.HARD, 9, 9)).isEqualTo(Difficulty.HARD);
        assertThat(ContestRules.difficulty(Difficulty.HARD, 10, 8)).isEqualTo(Difficulty.EASY);
        assertThat(ContestRules.difficulty(Difficulty.EASY, 20, 9)).isEqualTo(Difficulty.MEDIUM);
        assertThat(ContestRules.difficulty(Difficulty.EASY, 20, 8)).isEqualTo(Difficulty.HARD);
    }

    @Test
    void reviewStagesAdvanceAndRestart() {
        assertThat(ContestRules.nextStage(0, true)).isEqualTo(1);
        assertThat(ContestRules.nextStage(2, false)).isZero();
        assertThat(ContestRules.nextStage(3, true)).isNull();
    }

    @Test
    void resultChecksBlockMinimumsTotalAndEssays() {
        Rules rules = new Rules(List.of(new Block("Básicos", List.of("Língua Portuguesa"), 2, null),
                new Block("Específicos", List.of("Banco de Dados"), 3, 2)), 1, new BigDecimal("15"), new BigDecimal("8"), 3, List.of());
        List<Graded> items = new ArrayList<>(List.of(
                new Graded("Básicos", false, true, true), new Graded("Básicos", false, true, true),
                new Graded("Específicos", false, true, true), new Graded("Específicos", false, true, false),
                new Graded("Específicos", false, false, false)));

        Result pending = ContestRules.result(rules, false, items, List.of(), 1, new BigDecimal("15"));
        assertThat(pending.correct()).isEqualTo(3);
        assertThat(pending.passed()).isFalse();
        assertThat(pending.failed()).singleElement().asString().contains("Específicos");

        items.set(4, new Graded("Específicos", false, true, true));
        assertThat(ContestRules.result(rules, false, items, List.of(), 1, new BigDecimal("15")).passed()).isNull();
        Result done = ContestRules.result(rules, false, items, List.of(new BigDecimal("9.5")), 1, new BigDecimal("15"));
        assertThat(done.passed()).isTrue();
        assertThat(done.score()).isEqualByComparingTo("13.5");
        assertThat(done.maxScore()).isEqualByComparingTo("20");
        assertThat(ContestRules.result(rules, false, items, List.of(new BigDecimal("7")), 1, new BigDecimal("15")).passed()).isFalse();
    }

    @Test
    void penaltyTakesAPointForEachWrongTrueFalse() {
        Rules rules = new Rules(List.of(new Block("Itens", List.of("Redes de Computadores"), 4, null)), 0, BigDecimal.ZERO, null, null,
                List.of());
        List<Graded> items = List.of(new Graded("Itens", true, true, true), new Graded("Itens", true, true, true),
                new Graded("Itens", true, true, false), new Graded("Itens", true, false, false));
        Result result = ContestRules.result(rules, true, items, List.of(), 0, BigDecimal.ZERO);
        assertThat(result.objectiveScore()).isEqualByComparingTo("1");
        assertThat(result.passed()).isNull();
    }

    @Test
    void weekTargetsSplitTheGoalByWeight() {
        Map<String, Integer> weights = new LinkedHashMap<>();
        weights.put("Banco de Dados", 2);
        weights.put("Língua Portuguesa", 1);
        weights.put("Legislação", 1);
        assertThat(ContestRules.weekTargets(20, weights)).containsExactly(Map.entry("Banco de Dados", 70),
                Map.entry("Língua Portuguesa", 35), Map.entry("Legislação", 35));
    }
}
