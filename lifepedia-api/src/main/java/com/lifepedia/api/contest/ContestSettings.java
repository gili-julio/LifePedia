package com.lifepedia.api.contest;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Limites das correções de discursiva, mudados pelo admin (uma linha em {@code contest_settings}). */
@Component
public class ContestSettings {

    public record Limits(int day, int month) {
    }

    private final JdbcClient jdbc;

    public ContestSettings(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Limits limits() {
        return jdbc.sql("select essay_day_limit, essay_month_limit from contest_settings where id = 1")
                .query((rs, n) -> new Limits(rs.getInt(1), rs.getInt(2))).optional().orElse(new Limits(4, 20));
    }

    void update(int day, int month) {
        jdbc.sql("update contest_settings set essay_day_limit = :day, essay_month_limit = :month, updated_at = now() where id = 1")
                .param("day", day).param("month", month).update();
    }
}
