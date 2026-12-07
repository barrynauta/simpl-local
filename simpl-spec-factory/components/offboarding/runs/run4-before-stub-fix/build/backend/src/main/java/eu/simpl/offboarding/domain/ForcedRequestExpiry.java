package eu.simpl.offboarding.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;

/**
 * Expiry of a forced request (F3, D112, A36): the request's local time of day on the n-th working day
 * (Monday to Friday) after the request, in the time zone of the governance authority agent; a request on a
 * Saturday or Sunday counts from the next Monday at 00:00; summer time keeps the local time of day;
 * no holiday calendar. A fixed period, when configured, replaces the rule.
 */
public final class ForcedRequestExpiry {

    private ForcedRequestExpiry() {
    }

    public static Instant expiresAt(Instant requestedAt, ZoneId zone, int workingDays, Duration fixedPeriod) {
        if (fixedPeriod != null) {
            return requestedAt.plus(fixedPeriod);
        }
        ZonedDateTime start = requestedAt.atZone(zone);
        if (isWeekend(start.getDayOfWeek())) {
            start = start.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atStartOfDay(zone);
        }
        LocalDate date = start.toLocalDate();
        int counted = 0;
        while (counted < workingDays) {
            date = date.plusDays(1);
            if (!isWeekend(date.getDayOfWeek())) {
                counted++;
            }
        }
        return ZonedDateTime.of(date, start.toLocalTime(), zone).toInstant();
    }

    static boolean isWeekend(DayOfWeek day) {
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }
}
