package eu.europa.ec.simpl.offboarding.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Expiry of a forced request (F3, A36, D112): the local time of day on the third working day (Monday to Friday)
 * after the request, in the time zone of the governance authority agent; a weekend request counts from Monday
 * 00:00; summer time keeps the local time of day. A fixed period replaces the rule when configured (E107).
 */
public final class ForcedRequestExpiry {

    private final int workingDays;
    private final ZoneId zone;
    private final Duration fixedPeriod;

    public ForcedRequestExpiry(int workingDays, ZoneId zone, Duration fixedPeriod) {
        if (workingDays < 1) {
            throw new IllegalArgumentException("workingDays must be at least 1");
        }
        this.workingDays = workingDays;
        this.zone = zone;
        this.fixedPeriod = fixedPeriod;
    }

    public Instant expiresAt(Instant requestedAt) {
        if (fixedPeriod != null) {
            return requestedAt.plus(fixedPeriod);
        }
        ZonedDateTime start = requestedAt.atZone(zone);
        if (isWeekend(start.getDayOfWeek())) {
            start = nextMonday(start);
        }
        ZonedDateTime day = start;
        int counted = 0;
        while (counted < workingDays) {
            day = day.plusDays(1);
            if (!isWeekend(day.getDayOfWeek())) {
                counted++;
            }
        }
        return day.toInstant();
    }

    private static ZonedDateTime nextMonday(ZonedDateTime weekendDay) {
        ZonedDateTime day = weekendDay.toLocalDate().atStartOfDay(weekendDay.getZone());
        while (day.getDayOfWeek() != DayOfWeek.MONDAY) {
            day = day.plusDays(1);
        }
        return day;
    }

    private static boolean isWeekend(DayOfWeek day) {
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }
}
