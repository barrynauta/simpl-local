package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;

class DomainClockTest {

    private final DomainClock clock = new DomainClock();

    @Test
    void nowIsTruncatedToMicroseconds() {
        Instant now = clock.now();
        assertThat(now).isEqualTo(now.truncatedTo(ChronoUnit.MICROS));
    }

    @Test
    void aFixedInstantAdvancesFromItsPinnedPoint() {
        Instant pin = Instant.parse("2026-12-11T10:00:00.123456Z");
        clock.setFixed(pin);
        Instant first = clock.now();
        assertThat(first).isAfterOrEqualTo(pin);
        clock.clearFixed();
        assertThat(clock.now()).isAfter(first);
    }

    @Test
    void clearingTheFixedClockReturnsToRealTime() {
        clock.setFixed(Instant.parse("2000-01-01T00:00:00Z"));
        clock.clearFixed();
        assertThat(clock.now()).isAfter(Instant.parse("2020-01-01T00:00:00Z"));
    }
}
