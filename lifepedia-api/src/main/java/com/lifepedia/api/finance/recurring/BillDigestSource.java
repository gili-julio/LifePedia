package com.lifepedia.api.finance.recurring;

import com.lifepedia.api.finance.EntryType;
import com.lifepedia.api.finance.category.InvestmentCategories;
import com.lifepedia.api.notification.digest.DigestItem;
import com.lifepedia.api.notification.digest.DigestItem.Kind;
import com.lifepedia.api.notification.digest.DigestRecipient;
import com.lifepedia.api.notification.digest.DigestSection;
import com.lifepedia.api.notification.digest.SectionSource;
import com.lifepedia.api.user.AppModule;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Resumo: fixos de despesa (com dia de vencimento) que vencem no período de vencimentos (hoje e os próximos 3 dias; na
 * semana, os 7), com o valor do mês (ajuste, se houver). Dia 31 em mês mais curto vence no último dia. Investimento fica
 * fora. O valor só vai para a tela (que segue o "ocultar valores"); push e texto do aviso nunca levam valor.
 */
@Component
public class BillDigestSource extends SectionSource {

    /** Vencimentos de cada fixo ativo entre {@code :from} e {@code :to}. */
    private static final String DUE = """
            select r.user_id, r.id, r.description, c.name, coalesce(a.amount, r.amount), cast(g.d as date)
              from recurring_entries r
              join generate_series(cast(:from as date), cast(:to as date), interval '1 day') g(d)
                on least(r.day_of_month, extract(day from date_trunc('month', g.d) + interval '1 month - 1 day'))
                   = extract(day from g.d)
               and r.start_month <= cast(date_trunc('month', g.d) as date)
               and (r.end_month is null or r.end_month >= cast(date_trunc('month', g.d) as date))
              join categories c on c.id = r.category_id
              left join recurring_adjustments a on a.recurring_entry_id = r.id
                                               and a.month = cast(date_trunc('month', g.d) as date)
             where r.type = 'EXPENSE' and r.active and r.day_of_month is not null
            """;

    private final JdbcClient jdbc;

    public BillDigestSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Set<DigestSection> sections() {
        return EnumSet.of(DigestSection.BILLS);
    }

    @Override
    protected Map<UUID, List<DigestItem>> load(Collection<DigestRecipient> recipients) {
        List<Row> rows = jdbc.sql(DUE + " and r.user_id in (:ids)").param("ids", ids(recipients))
                .param("from", minFrom(recipients)).param("to", maxDueTo(recipients))
                .query((rs, n) -> {
                    if (InvestmentCategories.isInvestment(EntryType.EXPENSE, rs.getString(4))) return null;
                    return new Row(rs.getObject(1, UUID.class), new DigestItem(DigestSection.BILLS, AppModule.FINANCE,
                            Kind.BILL, rs.getObject(2, UUID.class), null, rs.getString(3), rs.getObject(6, LocalDate.class),
                            null, rs.getObject(5, BigDecimal.class), null));
                })
                .list().stream().filter(r -> r != null).toList();
        return group(rows, recipients, true);
    }
}
