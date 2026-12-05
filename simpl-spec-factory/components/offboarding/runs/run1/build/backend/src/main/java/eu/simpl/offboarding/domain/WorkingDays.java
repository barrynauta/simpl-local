package eu.simpl.offboarding.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Expiry of a forced off-boarding request (D112, E107). */
public final class WorkingDays {
    private WorkingDays() {
    }

    /**
     * requestedAt plus the given number of working days (Monday to Friday) in the zone, no holiday calendar;
     * a fixed period, when configured, wins.
     */
    public static Instant expiresAt(Instant requestedAt, int workingDays, ZoneId zone, Duration fixedPeriod) {
        if (fixedPeriod != null) {
            return requestedAt.plus(fixedPeriod);
        }
        ZonedDateTime t = requestedAt.atZone(zone);
        int counted = 0;
        while (counted < workingDays) {
            t = t.plusDays(1);
            DayOfWeek d = t.getDayOfWeek();
            if (d != DayOfWeek.SATURDAY && d != DayOfWeek.SUNDAY) {
                counted++;
            }
        }
        return t.toInstant();
    }
}
