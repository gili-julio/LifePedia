package com.lifepedia.api.notification.digest;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;

/** A cada minuto: manda os resumos do dia e da semana que venceram (cada pessoa no seu horário e fuso). */
@Component
public class DailyDigestJob {

    private final DailyDigestService daily;
    private final WeeklyDigestService weekly;
    private final Clock clock;

    public DailyDigestJob(DailyDigestService daily, WeeklyDigestService weekly, Clock clock) {
        this.daily = daily;
        this.weekly = weekly;
        this.clock = clock;
    }

    @Scheduled(cron = "30 * * * * *", zone = "${lifepedia.time.zone}")
    public void run() {
        Instant now = clock.instant();
        daily.run(now);
        weekly.run(now);
    }
}
