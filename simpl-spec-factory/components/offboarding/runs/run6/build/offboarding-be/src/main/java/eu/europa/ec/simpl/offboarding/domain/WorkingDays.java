package eu.europa.ec.simpl.offboarding.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Expiry of a forced request (F3, A36, D112): the request's local time of day on the third working day after it,
 * Monday to Friday in the time zone of the governance authority agent; a request on Saturday or Sunday counts from
 * the next Monday at 00:00; summer time keeps the local time of day; no holiday calendar. A fixed period replaces the
 * rule when configured (E107).
 */
public final class WorkingDays {
    private WorkingDays() {}

    public static Instant expiresAt(Instant requestedAt, ZoneId zone, int workingDays, Duration fixedPeriod) {
        if (fixedPeriod != null && !fixedPeriod.isZero() && !fixedPeriod.isNegative()) {
            return requestedAt.plus(fixedPeriod);
        }
        ZonedDateTime local = requestedAt.atZone(zone);
        LocalDate date = local.toLocalDate();
        LocalTime time = local.toLocalTime();
        if (isWeekend(date)) {
            while (isWeekend(date)) {
                date = date.plusDays(1);
            }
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

    static boolean isWeekend(LocalDate d) {
        return d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY;
    }
}
