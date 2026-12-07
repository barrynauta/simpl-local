package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.Test;

class ForcedRequestExpiryTest {

    private static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");

    private static Instant at(String local) {
        return ZonedDateTime.of(java.time.LocalDateTime.parse(local), BRUSSELS).toInstant();
    }

    @Test
    void fixedPeriodReplacesRule() {
        Instant start = Instant.parse("2026-03-04T10:00:00Z");
        assertThat(ForcedRequestExpiry.expiresAt(start, BRUSSELS, 3, Duration.ofHours(5))).isEqualTo(start.plus(Duration.ofHours(5)));
    }

    @Test
    void mondayPlusThreeWorkingDaysKeepsTimeOfDay() {
        assertThat(ForcedRequestExpiry.expiresAt(at("2026-03-02T09:30:00"), BRUSSELS, 3, null)).isEqualTo(at("2026-03-05T09:30:00"));
    }

    @Test
    void wednesdaySkipsWeekend() {
        assertThat(ForcedRequestExpiry.expiresAt(at("2026-03-04T15:00:00"), BRUSSELS, 3, null)).isEqualTo(at("2026-03-09T15:00:00"));
    }

    @Test
    void fridayCountsFromMonday() {
        assertThat(ForcedRequestExpiry.expiresAt(at("2026-03-06T12:00:00"), BRUSSELS, 3, null)).isEqualTo(at("2026-03-11T12:00:00"));
    }

    @Test
    void saturdayExpiresThursdayMidnight() {
        Instant result = ForcedRequestExpiry.expiresAt(at("2026-03-07T14:20:00"), BRUSSELS, 3, null);
        assertThat(result).isEqualTo(at("2026-03-12T00:00:00"));
        assertThat(result.atZone(BRUSSELS).getDayOfWeek()).isEqualTo(DayOfWeek.THURSDAY);
    }

    @Test
    void sundayExpiresThursdayMidnight() {
        assertThat(ForcedRequestExpiry.expiresAt(at("2026-03-08T23:59:00"), BRUSSELS, 3, null)).isEqualTo(at("2026-03-12T00:00:00"));
    }

    @Test
    void zoneIsUsedForTheDayOfTheWeek() {
        // 2026-03-06 23:30 UTC is already Saturday 00:30 in Brussels
        Instant requested = Instant.parse("2026-03-06T23:30:00Z");
        assertThat(ForcedRequestExpiry.expiresAt(requested, BRUSSELS, 3, null)).isEqualTo(at("2026-03-12T00:00:00"));
        assertThat(ForcedRequestExpiry.expiresAt(requested, ZoneId.of("UTC"), 3, null)).isEqualTo(Instant.parse("2026-03-11T23:30:00Z"));
    }

    @Test
    void summerTimeKeepsLocalTime() {
        // Friday 27 March 2026, clocks go forward on Sunday 29 March
        Instant result = ForcedRequestExpiry.expiresAt(at("2026-03-27T10:00:00"), BRUSSELS, 1, null);
        assertThat(result).isEqualTo(at("2026-03-30T10:00:00"));
        assertThat(result).isEqualTo(Instant.parse("2026-03-30T08:00:00Z"));
    }

    @Test
    void zeroWorkingDaysOnWeekdayIsSameInstant() {
        Instant start = at("2026-03-04T10:00:00");
        assertThat(ForcedRequestExpiry.expiresAt(start, BRUSSELS, 0, null)).isEqualTo(start);
    }

    @Test
    void weekendRule() {
        assertThat(ForcedRequestExpiry.isWeekend(DayOfWeek.SATURDAY)).isTrue();
        assertThat(ForcedRequestExpiry.isWeekend(DayOfWeek.SUNDAY)).isTrue();
        assertThat(ForcedRequestExpiry.isWeekend(DayOfWeek.FRIDAY)).isFalse();
        assertThat(ForcedRequestExpiry.isWeekend(DayOfWeek.MONDAY)).isFalse();
    }
}
