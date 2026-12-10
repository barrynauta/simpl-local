package eu.europa.ec.simpl.offboarding.service;

import java.time.Duration;

/** A point in (monotonic) time after which a step is abandoned (M6, A22). */
public final class Deadline {
    private final long endNanos;

    private Deadline(long endNanos) {
        this.endNanos = endNanos;
    }

    public static Deadline in(Duration duration) {
        return new Deadline(System.nanoTime() + duration.toNanos());
    }

    public static Deadline none() {
        return in(Duration.ofDays(1));
    }

    public Duration remaining() {
        long left = endNanos - System.nanoTime();
        return left > 0 ? Duration.ofNanos(left) : Duration.ZERO;
    }

    public boolean passed() {
        return remaining().isZero();
    }

    /** The shorter of this deadline and the given one from now. */
    public Deadline cap(Duration duration) {
        return new Deadline(Math.min(endNanos, System.nanoTime() + duration.toNanos()));
    }

    /** The time a single call may take: the call timeout, cut to what is left. */
    public Duration forCall(Duration callTimeout) {
        Duration left = remaining();
        return left.compareTo(callTimeout) < 0 ? left : callTimeout;
    }
}
