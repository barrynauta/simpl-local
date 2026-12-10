package eu.europa.ec.simpl.offboarding.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Expiry of a forced request: 3 working days, Monday to Friday, in the time zone of the governance authority agent;
 * the local time of day is kept; a weekend request counts from Monday 00:00 (F3, A36, D112). A fixed period replaces
 * the rule when configured (E107).
 */
public final class ExpiryCalculator {
    private final ZoneId zone;
    private final int workingDays;
    private final Duration fixedPeriod;

    public ExpiryCalculator(ZoneId zone, int workingDays, Duration fixedPeriod) {
        if (workingDays < 1) {
            throw new IllegalArgumentException("working days must be at least 1");
        }
        this.zone = zone;
        this.workingDays = workingDays;
        this.fixedPeriod = fixedPeriod;
    }

    public Instant expiresAt(Instant requestedAt) {
        if (fixedPeriod != null) {
            return requestedAt.plus(fixedPeriod);
        }
        ZonedDateTime local = requestedAt.atZone(zone);
        LocalDate date = local.toLocalDate();
        LocalTime time = local.toLocalTime();
        if (isWeekend(date)) {
            date = nextMonday(date);
            time = LocalTime.MIDNIGHT;
        }
        int added = 0;
        while (added < workingDays) {
            date = date.plusDays(1);
            if (!isWeekend(date)) {
                added++;
            }
        }
        return ZonedDateTime.of(date, time, zone).toInstant();
    }

    static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    private static LocalDate nextMonday(LocalDate date) {
        LocalDate next = date.plusDays(1);
        while (next.getDayOfWeek() != DayOfWeek.MONDAY) {
            next = next.plusDays(1);
        }
        return next;
    }
}
