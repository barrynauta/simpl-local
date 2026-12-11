package eu.europa.ec.simpl.offboarding.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The one clock of the domain time (E117, E120), truncated to microseconds at the source (D159). With the test clock
 * enabled an instant can be set; the clock then advances from it in real time.
 */
public class DomainClock {
    private final Clock system;
    private final boolean testClockEnabled;
    private final AtomicReference<Duration> offset = new AtomicReference<>(Duration.ZERO);

    public DomainClock(Clock system, boolean testClockEnabled) {
        this.system = system;
        this.testClockEnabled = testClockEnabled;
    }

    public Instant now() {
        return system.instant().plus(offset.get()).truncatedTo(ChronoUnit.MICROS);
    }

    public boolean testClockEnabled() {
        return testClockEnabled;
    }

    public void set(Instant instant) {
        if (!testClockEnabled) {
            throw new IllegalStateException("test clock is not enabled");
        }
        offset.set(Duration.between(system.instant(), instant));
    }

    public void reset() {
        offset.set(Duration.ZERO);
    }
}
