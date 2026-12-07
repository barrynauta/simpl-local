package eu.simpl.offboarding.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Expiry of a forced request (F3, D112, A36): the local time of day on the third working day (Monday to Friday)
 * after the request, in the time zone of the governance authority agent; a weekend request counts from Monday
 * 00:00; a change of summer time keeps the local time of day. A fixed period replaces the rule when configured.
 */
public final class WorkingDayExpiry {
    private WorkingDayExpiry() {
    }

    public static Instant expiresAt(Instant requestedAt, ZoneId zone, int workingDays, Duration fixedPeriod) {
        if (fixedPeriod != null) {
            return requestedAt.plus(fixedPeriod);
        }
        ZonedDateTime start = requestedAt.atZone(zone);
        if (weekend(start.getDayOfWeek())) {
            while (weekend(start.getDayOfWeek())) {
                start = start.plusDays(1);
            }
            start = start.toLocalDate().atTime(LocalTime.MIDNIGHT).atZone(zone);
        }
        ZonedDateTime end = start;
        int counted = 0;
        while (counted < workingDays) {
            end = end.plusDays(1);
            if (!weekend(end.getDayOfWeek())) {
                counted++;
            }
        }
        return end.toLocalDateTime().atZone(zone).toInstant();
    }

    private static boolean weekend(DayOfWeek day) {
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }
}
