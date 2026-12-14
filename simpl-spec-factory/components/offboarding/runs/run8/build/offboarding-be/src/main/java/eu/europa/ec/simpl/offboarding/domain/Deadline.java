package eu.europa.ec.simpl.offboarding.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** A point in time by which work must end (M6: checks 30 s, whole call 60 s). Uses the system clock. */
public final class Deadline {

    private final Clock clock;
    private final Instant end;

    private Deadline(Clock clock, Instant end) {
        this.clock = clock;
        this.end = end;
    }

    public static Deadline in(Clock clock, Duration duration) {
        return new Deadline(clock, clock.instant().plus(duration));
    }

    public Duration remaining() {
        Duration left = Duration.between(clock.instant(), end);
        return left.isNegative() ? Duration.ZERO : left;
    }

    public boolean expired() {
        return !clock.instant().isBefore(end);
    }

    /** The smaller of the given timeout and the time left. */
    public Duration cap(Duration timeout) {
        Duration left = remaining();
        return left.compareTo(timeout) < 0 ? left : timeout;
    }

    /** A deadline that ends at the earlier of this one and the given one. */
    public Deadline earliest(Deadline other) {
        return end.isBefore(other.end) ? this : other;
    }
}
