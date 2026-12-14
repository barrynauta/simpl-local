package eu.europa.ec.simpl.offboarding.config;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The one clock of the domain (D159): every instant is truncated to microseconds, the precision of PostgreSQL.
 * With the test clock enabled (E117, test stack only) the time can be set and then advances in real time; it
 * drives only the domain times, never token validation (E120).
 */
public class DomainClock extends Clock {

    private final Clock system;
    private final boolean settable;
    private final AtomicReference<Duration> offset = new AtomicReference<>(Duration.ZERO);

    public DomainClock(Clock system, boolean settable) {
        this.system = system;
        this.settable = settable;
    }

    public boolean settable() {
        return settable;
    }

    /** Sets the current domain time; it advances in real time from here. */
    public void set(Instant instant) {
        if (!settable) {
            throw new IllegalStateException("The test clock is not enabled");
        }
        offset.set(Duration.between(system.instant(), instant));
    }

    public void reset() {
        offset.set(Duration.ZERO);
    }

    @Override
    public Instant instant() {
        return system.instant().plus(offset.get()).truncatedTo(ChronoUnit.MICROS);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        throw new UnsupportedOperationException("The domain clock is UTC");
    }
}
