package eu.simpl.offboarding.clients;

import java.time.Duration;

/** A point in time (monotonic clock) by which work must end (A22, M6). */
public record Deadline(long nanos) {

    public static Deadline in(Duration duration) {
        return new Deadline(System.nanoTime() + duration.toNanos());
    }

    public static Deadline of(long startNanos, Duration duration) {
        return new Deadline(startNanos + duration.toNanos());
    }

    public Duration remaining() {
        long left = nanos - System.nanoTime();
        return left > 0 ? Duration.ofNanos(left) : Duration.ZERO;
    }

    public boolean passed() {
        return System.nanoTime() >= nanos;
    }

    /** The smaller of the given limit and the time left. */
    public Duration cap(Duration limit) {
        Duration left = remaining();
        return left.compareTo(limit) < 0 ? left : limit;
    }

    public Deadline minus(Duration margin) {
        return new Deadline(nanos - margin.toNanos());
    }
}
