package eu.simpl.offboarding.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Expiry of a forced off-boarding request (F3, D112, A36): the request's local time of day on the third
 * working day (Monday to Friday) after the request, in the governance authority's time zone. A request on a
 * Saturday or Sunday counts from the next Monday at 00:00. Summer time keeps the local time of day. A fixed
 * period, when configured, replaces the rule (E107).
 */
public final class ExpiryCalculator {

    private ExpiryCalculator() {
    }

    public static Instant expiresAt(Instant requestedAt, ZoneId zone, int workingDays, Duration fixedPeriod) {
        if (fixedPeriod != null && !fixedPeriod.isZero() && !fixedPeriod.isNegative()) {
            return requestedAt.plus(fixedPeriod);
        }
        ZonedDateTime start = requestedAt.atZone(zone);
        LocalDate date = start.toLocalDate();
        LocalTime time = start.toLocalTime();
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

    static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }
}
