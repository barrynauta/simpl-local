package eu.simpl.offboarding.client;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;

/** Bounded retry for transient errors (A22, C7, ARCH-33). */
public final class Calls {

    private Calls() {
    }

    /** The outcome of one try. */
    public sealed interface Outcome<T> permits Ok, Transient, Permanent {
    }

    /** 200 with a valid body. */
    public record Ok<T>(T value) implements Outcome<T> {
    }

    /** Timeout, connection failure, 502, 503, 504: retried. */
    public record Transient<T>(String why) implements Outcome<T> {
    }

    /** Anything else: not retried. */
    public record Permanent<T>(String why) implements Outcome<T> {
    }

    /** Sleeps between tries; replaceable in tests. */
    public interface Sleeper {
        void sleep(Duration d) throws InterruptedException;
    }

    public static final Sleeper REAL_SLEEP = d -> Thread.sleep(d.toMillis());

    /**
     * Runs the call, retrying transient outcomes after each of the waits, as long as the wait ends before the
     * deadline. Returns the last outcome.
     */
    public static <T> Outcome<T> withRetry(Supplier<Outcome<T>> call, List<Duration> waits, Instant deadline,
                                           Sleeper sleeper) {
        Outcome<T> outcome = call.get();
        for (Duration wait : waits) {
            if (!(outcome instanceof Transient<T>)) {
                return outcome;
            }
            if (deadline != null && Instant.now().plus(wait).isAfter(deadline)) {
                return outcome;
            }
            try {
                sleeper.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return outcome;
            }
            outcome = call.get();
        }
        return outcome;
    }

    /** Whether an HTTP status is retried (C7). */
    public static boolean transientStatus(int status) {
        return status == 502 || status == 503 || status == 504;
    }
}
