package com.lifepedia.api.vehicle;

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
 * Resumo: documentos (IPVA, licenciamento, seguro...) e revisões ainda não feitas que vencem no período de vencimentos,
 * para quem recebe os avisos do veículo (dono e quem lança: compartilhado com a pessoa ou com um grupo dela, papel
 * {@code LOG} ou {@code EDIT}). Itens por km ficam no aviso de manutenção (dependem do ritmo calculado). Uma consulta.
 */
@Component
public class VehicleDigestSource extends SectionSource {

    private static final String ACCESS = """
            with access as (
                select v.id as vehicle_id, v.user_id from vehicles v where v.archived_at is null and v.user_id in (:ids)
                union
                select s.vehicle_id, s.user_id from vehicle_shares s
                 where s.user_id in (:ids) and s.role in ('LOG', 'EDIT')
                union
                select s.vehicle_id, m.user_id from vehicle_shares s join group_members m on m.group_id = s.group_id
                 where m.user_id in (:ids) and s.role in ('LOG', 'EDIT')
            )
            select a.user_id, 'DOCUMENT', d.id, v.id, d.name, d.due_on, d.amount, v.name
              from access a join vehicles v on v.id = a.vehicle_id and v.archived_at is null
              join vehicle_documents d on d.vehicle_id = v.id
             where d.due_on between :from and :to
            union all
            select a.user_id, 'REVISION', r.id, v.id, r.name, r.due_on, null, v.name
              from access a join vehicles v on v.id = a.vehicle_id and v.archived_at is null
              join vehicle_revisions r on r.vehicle_id = v.id
             where r.done_on is null and r.due_on between :from and :to
            """;

    private final JdbcClient jdbc;

    public VehicleDigestSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Set<DigestSection> sections() {
        return EnumSet.of(DigestSection.VEHICLES);
    }

    @Override
    protected Map<UUID, List<DigestItem>> load(Collection<DigestRecipient> recipients) {
        List<Row> rows = jdbc.sql(ACCESS).param("ids", ids(recipients))
                .param("from", minFrom(recipients)).param("to", maxDueTo(recipients))
                .query((rs, n) -> new Row(rs.getObject(1, UUID.class), new DigestItem(DigestSection.VEHICLES,
                        AppModule.VEHICLES, "DOCUMENT".equals(rs.getString(2)) ? Kind.VEHICLE_DOCUMENT : Kind.VEHICLE_REVISION,
                        rs.getObject(3, UUID.class), rs.getObject(4, UUID.class), rs.getString(5),
                        rs.getObject(6, LocalDate.class), null, rs.getObject(7, BigDecimal.class), rs.getString(8))))
                .list();
        return group(rows, recipients, true);
    }
}
