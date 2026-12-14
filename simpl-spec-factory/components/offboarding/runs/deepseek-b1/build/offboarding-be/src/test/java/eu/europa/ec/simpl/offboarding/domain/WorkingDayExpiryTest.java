package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;

class WorkingDayExpiryTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Brussels");

    private static Instant at(LocalDate date, int hour) {
        return ZonedDateTime.of(date, LocalTime.of(hour, 15), ZONE).toInstant();
    }

    @Test
    void threeWorkingDaysFromAMondayLandsOnThursday() {
        Instant requested = at(LocalDate.of(2026, 12, 7), 10); // Monday
        Instant expiry = WorkingDayExpiry.expiresAt(requested, ZONE, 3);
        assertThat(expiry.atZone(ZONE).toLocalDate()).isEqualTo(LocalDate.of(2026, 12, 10)); // Thursday
        assertThat(expiry.atZone(ZONE).toLocalTime()).isEqualTo(LocalTime.of(10, 15));
    }

    @Test
    void threeWorkingDaysFromAFridaySkipsTheWeekend() {
        Instant requested = at(LocalDate.of(2026, 12, 4), 9); // Friday
        Instant expiry = WorkingDayExpiry.expiresAt(requested, ZONE, 3);
        assertThat(expiry.atZone(ZONE).toLocalDate()).isEqualTo(LocalDate.of(2026, 12, 9)); // Wednesday
    }

    @Test
    void aSaturdayRequestCountsFromTheNextMondayAtMidnight() {
        Instant requested = at(LocalDate.of(2026, 12, 5), 12); // Saturday
        Instant expiry = WorkingDayExpiry.expiresAt(requested, ZONE, 1);
        assertThat(expiry.atZone(ZONE).toLocalDate()).isEqualTo(LocalDate.of(2026, 12, 8)); // Tuesday
        assertThat(expiry.atZone(ZONE).toLocalTime()).isEqualTo(LocalTime.MIDNIGHT);
    }

    @Test
    void aSundayRequestCountsFromTheNextMondayAtMidnight() {
        Instant requested = at(LocalDate.of(2026, 12, 6), 12); // Sunday
        Instant expiry = WorkingDayExpiry.expiresAt(requested, ZONE, 1);
        assertThat(expiry.atZone(ZONE).toLocalDate()).isEqualTo(LocalDate.of(2026, 12, 8)); // Tuesday
        assertThat(expiry.atZone(ZONE).toLocalTime()).isEqualTo(LocalTime.MIDNIGHT);
    }

    @Test
    void zeroWorkingDaysYieldsTheSameDay() {
        Instant requested = at(LocalDate.of(2026, 12, 9), 8); // Wednesday
        Instant expiry = WorkingDayExpiry.expiresAt(requested, ZONE, 0);
        assertThat(expiry.atZone(ZONE).toLocalDate()).isEqualTo(LocalDate.of(2026, 12, 9));
        assertThat(expiry.atZone(ZONE).toLocalTime()).isEqualTo(LocalTime.of(8, 15));
    }
}
