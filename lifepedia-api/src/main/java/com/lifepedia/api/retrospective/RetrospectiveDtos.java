package com.lifepedia.api.retrospective;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class RetrospectiveDtos {

    private RetrospectiveDtos() {
    }

    /**
     * Resumo de um ano; bloco nulo = módulo escondido no perfil ou sem nada no ano.
     *
     * @param years    anos que dá para abrir (do cadastro da conta até o atual), do mais novo ao mais antigo
     * @param to       último dia contado (hoje, se o ano ainda não acabou)
     * @param complete o ano já acabou
     */
    public record Retrospective(int year, List<Integer> years, LocalDate from, LocalDate to, boolean complete,
                                Finance finance, Tasks tasks, Notes notes, Attendance attendance, School school,
                                Contests contests, Vehicles vehicles, Deliveries deliveries, Achievements achievements,
                                Groups groups) {
    }

    /**
     * Ganhos x gastos do ano (fixos com os ajustes de cada mês + ocasionais pelo mês), como no resumo do financeiro.
     *
     * @param expense      gastos sem investimento
     * @param balance      ganhos menos gastos e investido
     * @param savedPercent quanto dos ganhos sobrou (saldo / ganhos, para baixo; nunca 0 ou 100 se não for exato), nulo sem ganhos
     * @param categories   até 5 categorias de gasto, da maior para a menor
     */
    public record Finance(BigDecimal income, BigDecimal expense, BigDecimal invested, BigDecimal balance,
                          Integer savedPercent, int entries, List<CategoryShare> categories) {
    }

    /** @param percent parte dos gastos do ano (sem investimento) */
    public record CategoryShare(String name, String color, BigDecimal total, int percent) {
    }

    /**
     * @param done      tarefas concluídas pela pessoa no ano (pessoais e de grupo, sem hábitos)
     * @param groupDone dessas, as de grupo
     * @param habitDays dias de hábito marcados como feitos no ano
     * @param byMonth   tarefas concluídas em cada mês (12 posições, janeiro primeiro, sem hábitos)
     * @param bestMonth mês com mais tarefas concluídas ({@code yyyy-MM})
     * @param habit     maior sequência de um hábito pessoal no ano
     */
    public record Tasks(long done, long groupDone, long habitDays, List<Long> byMonth, String bestMonth, Habit habit) {
    }

    public record Habit(String title, int best) {
    }

    /** @param created notas criadas pela pessoa no ano (fora modelos e lixeira) */
    public record Notes(long created) {
    }

    /** Marcações dos compromissos no ano; {@code rate} = presenças / (presenças + faltas). */
    public record Attendance(long present, long absent, long canceled, Integer rate) {
    }

    /**
     * Vínculo com mais matérias nos semestres do ano.
     *
     * @param average média ponderada pela carga horária das matérias com média no ano
     * @param index   índice (média ponderada) com tudo até o fim do ano
     */
    public record School(String course, long courses, long passed, long hours, BigDecimal average, BigDecimal index) {
    }

    /** @param rate acertos / respondidas */
    public record Contests(long answered, long correct, Integer rate, long essays, long attempts) {
    }

    /** Veículos da pessoa: km pelas leituras, abastecimentos e gasto do ano. */
    public record Vehicles(long km, long fuelUps, BigDecimal liters, BigDecimal spent) {
    }

    /** @param tracked entregas cadastradas no ano */
    public record Deliveries(long delivered, long tracked) {
    }

    /** @param unlocked níveis de conquista alcançados no ano */
    public record Achievements(long unlocked) {
    }

    /** @param total grupos em que a pessoa está hoje */
    public record Groups(long joined, long total, long messages) {
    }
}
