package eu.europa.ec.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TestClockEndpointTest {

    @Test
    void setClockPinsTheDomainClock() {
        DomainClock clock = new DomainClock();
        TestClockEndpoint endpoint = new TestClockEndpoint(clock);
        Instant instant = Instant.parse("2026-12-11T10:00:00Z");

        endpoint.setClock(Map.of("instant", instant.toString()));

        assertThat(clock.now()).isAfterOrEqualTo(instant);
    }

    @Test
    void clearClockReturnsToTheSystemClock() {
        DomainClock clock = new DomainClock();
        TestClockEndpoint endpoint = new TestClockEndpoint(clock);

        endpoint.setClock(Map.of("instant", "2026-12-11T10:00:00Z"));
        endpoint.clearClock();

        assertThat(clock.now()).isCloseTo(Instant.now(), within(5, ChronoUnit.SECONDS));
    }
}
