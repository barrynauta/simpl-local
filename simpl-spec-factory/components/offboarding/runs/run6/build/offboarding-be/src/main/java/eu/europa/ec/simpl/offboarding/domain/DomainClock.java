package eu.europa.ec.simpl.offboarding.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The one clock of the domain (E117, E120, D159): every instant is truncated to microseconds here, the precision of
 * PostgreSQL timestamptz. A test clock can set the current instant; it then advances in real time. Token validation
 * never uses this clock.
 */
public class DomainClock {
    private final Clock system;
    private final boolean testClockAllowed;
    private final AtomicReference<Duration> offset = new AtomicReference<>(Duration.ZERO);

    public DomainClock(Clock system, boolean testClockAllowed) {
        this.system = system;
        this.testClockAllowed = testClockAllowed;
    }

    public Instant now() {
        return system.instant().plus(offset.get()).truncatedTo(ChronoUnit.MICROS);
    }

    public boolean testClockAllowed() {
        return testClockAllowed;
    }

    public void set(Instant instant) {
        if (!testClockAllowed) {
            throw new IllegalStateException("test clock disabled");
        }
        offset.set(Duration.between(system.instant(), instant));
    }

    public void reset() {
        offset.set(Duration.ZERO);
    }
}
