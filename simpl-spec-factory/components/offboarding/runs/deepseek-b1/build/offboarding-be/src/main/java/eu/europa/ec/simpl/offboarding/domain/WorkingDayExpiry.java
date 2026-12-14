package eu.europa.ec.simpl.offboarding.domain;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Computes the expiry of a forced off-boarding request (A36, F3): the request's local time of day
 * on the N-th working day (Monday to Friday) after the request, in the governance authority's time
 * zone. A request on a Saturday or Sunday counts from the next Monday at 00:00. Public holidays are
 * not counted. A change of summer time keeps the local time of day.
 */
public final class WorkingDayExpiry {

    private WorkingDayExpiry() {}

    public static Instant expiresAt(Instant requestedAt, ZoneId zone, int workingDays) {
        ZonedDateTime start = requestedAt.atZone(zone);
        DayOfWeek dow = start.getDayOfWeek();
        if (dow == DayOfWeek.SATURDAY) {
            start = start.plusDays(2).toLocalDate().atStartOfDay(zone);
        } else if (dow == DayOfWeek.SUNDAY) {
            start = start.plusDays(1).toLocalDate().atStartOfDay(zone);
        }
        LocalDate date = start.toLocalDate();
        LocalTime time = start.toLocalTime();
        int added = 0;
        while (added < workingDays) {
            date = date.plusDays(1);
            if (date.getDayOfWeek() != DayOfWeek.SATURDAY && date.getDayOfWeek() != DayOfWeek.SUNDAY) {
                added++;
            }
        }
        return ZonedDateTime.of(date, time, zone).toInstant();
    }
}
