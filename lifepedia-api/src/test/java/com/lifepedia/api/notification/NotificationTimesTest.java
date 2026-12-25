package com.lifepedia.api.notification;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationTimesTest {

    private static final ZoneId SP = ZoneId.of("America/Sao_Paulo");
    private static final LocalDate DAY = LocalDate.of(2026, 3, 10);
    private static final LocalTime NIGHT = LocalTime.of(22, 0);
    private static final LocalTime MORNING = LocalTime.of(7, 0);

    @Test
    void quietAcrossMidnight() {
        assertThat(NotificationTimes.quietUntil(NIGHT, MORNING, SP, at(DAY, 21, 59))).isNull();
        assertThat(NotificationTimes.quietUntil(NIGHT, MORNING, SP, at(DAY, 22, 0))).isEqualTo(at(DAY.plusDays(1), 7, 0));
        assertThat(NotificationTimes.quietUntil(NIGHT, MORNING, SP, at(DAY, 23, 59))).isEqualTo(at(DAY.plusDays(1), 7, 0));
        assertThat(NotificationTimes.quietUntil(NIGHT, MORNING, SP, at(DAY, 3, 0))).isEqualTo(at(DAY, 7, 0));
        assertThat(NotificationTimes.quietUntil(NIGHT, MORNING, SP, at(DAY, 7, 0))).isNull();
    }

    @Test
    void quietWithinTheSameDay() {
        LocalTime start = LocalTime.of(13, 0);
        LocalTime end = LocalTime.of(14, 30);
        assertThat(NotificationTimes.quietUntil(start, end, SP, at(DAY, 12, 59))).isNull();
        assertThat(NotificationTimes.quietUntil(start, end, SP, at(DAY, 13, 0))).isEqualTo(at(DAY, 14, 30));
        assertThat(NotificationTimes.quietUntil(start, end, SP, at(DAY, 14, 30))).isNull();
    }

    @Test
    void quietUsesTheGivenZone() {
        ZoneId tokyo = ZoneId.of("Asia/Tokyo");
        Instant spMorning = at(DAY, 10, 0);
        assertThat(NotificationTimes.quietUntil(NIGHT, MORNING, SP, spMorning)).isNull();
        assertThat(NotificationTimes.quietUntil(NIGHT, MORNING, tokyo, spMorning))
                .isEqualTo(DAY.plusDays(1).atTime(7, 0).atZone(tokyo).toInstant());
    }

    @Test
    void digestSlotsAndCatchUp() {
        LocalTime eight = LocalTime.of(8, 0);
        assertThat(NotificationTimes.lastDigestSlot(eight, SP, at(DAY, 7, 59)).toLocalDate()).isEqualTo(DAY.minusDays(1));
        assertThat(NotificationTimes.lastDigestSlot(eight, SP, at(DAY, 8, 0)).toLocalDate()).isEqualTo(DAY);

        var slot = NotificationTimes.lastDigestSlot(eight, SP, at(DAY, 9, 0));
        assertThat(NotificationTimes.digestDue(slot, null, at(DAY, 9, 0))).isTrue();
        assertThat(NotificationTimes.digestDue(slot, DAY.minusDays(1), at(DAY, 9, 0))).isTrue();
        assertThat(NotificationTimes.digestDue(slot, DAY, at(DAY, 9, 0))).isFalse();
        assertThat(NotificationTimes.digestDue(slot, null, at(DAY, 11, 1))).isFalse();

        assertThat(NotificationTimes.nextDigest(eight, SP, null, at(DAY, 7, 0)).toInstant()).isEqualTo(at(DAY, 8, 0));
        assertThat(NotificationTimes.nextDigest(eight, SP, DAY, at(DAY, 9, 0)).toInstant()).isEqualTo(at(DAY.plusDays(1), 8, 0));
        assertThat(NotificationTimes.nextDigest(LocalTime.of(23, 30), SP, null, at(DAY.plusDays(1), 0, 15)).toLocalDate())
                .isEqualTo(DAY);
    }

    @Test
    void nextDigestNeverPromisesADayThatAlreadyHadOne() {
        LocalTime evening = LocalTime.of(20, 0);
        // Resumo saiu hoje às 8h e a pessoa mudou para 20h: o próximo é amanhã, não hoje.
        assertThat(NotificationTimes.nextDigest(evening, SP, DAY, at(DAY, 10, 0)).toInstant())
                .isEqualTo(at(DAY.plusDays(1), 20, 0));
        assertThat(NotificationTimes.nextDigest(evening, SP, DAY, at(DAY, 21, 0)).toInstant())
                .isEqualTo(at(DAY.plusDays(1), 20, 0));
        assertThat(NotificationTimes.nextDigest(evening, SP, DAY.minusDays(1), at(DAY, 10, 0)).toInstant())
                .isEqualTo(at(DAY, 20, 0));
    }

    @Test
    void nextWeeklyIsTheChosenWeekdayAndNeverRepeatsADay() {
        LocalTime eight = LocalTime.of(8, 0);
        // 10/03/2026 é uma terça.
        assertThat(NotificationTimes.nextWeekly(eight, SP, DayOfWeek.TUESDAY, null, at(DAY, 7, 0)).toInstant())
                .isEqualTo(at(DAY, 8, 0));
        assertThat(NotificationTimes.nextWeekly(eight, SP, DayOfWeek.TUESDAY, null, at(DAY, 9, 0)).toInstant())
                .isEqualTo(at(DAY, 8, 0));
        assertThat(NotificationTimes.nextWeekly(eight, SP, DayOfWeek.TUESDAY, DAY, at(DAY, 9, 0)).toInstant())
                .isEqualTo(at(DAY.plusDays(7), 8, 0));
        assertThat(NotificationTimes.nextWeekly(eight, SP, DayOfWeek.MONDAY, null, at(DAY, 9, 0)).toInstant())
                .isEqualTo(at(DAY.plusDays(6), 8, 0));
        assertThat(NotificationTimes.weeklyDue(at(DAY, 8, 0).atZone(SP), DayOfWeek.MONDAY, null, at(DAY, 8, 1))).isFalse();
    }

    private static Instant at(LocalDate day, int hour, int minute) {
        return day.atTime(hour, minute).atZone(SP).toInstant();
    }
}
