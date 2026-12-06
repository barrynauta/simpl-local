package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.AppClock;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Function;

/** Bounded retry of a check call (A22, ARCH-33): one call and a retry after each wait, within a deadline. */
public final class Retrying {
    private Retrying() {
    }

    /** Runs the call; the function gets the time limit for this try. */
    public static CallOutcome run(Function<Duration, CallOutcome> call, List<Duration> waits, Duration callTimeout,
                                  Instant deadline, AppClock clock) {
        CallOutcome last = CallOutcome.transientFailure();
        for (int i = 0; i <= waits.size(); i++) {
            if (i > 0 && !sleep(waits.get(i - 1), deadline, clock)) {
                return last;
            }
            Duration left = Duration.between(clock.now(), deadline);
            if (left.isNegative() || left.isZero()) {
                return last;
            }
            last = call.apply(left.compareTo(callTimeout) < 0 ? left : callTimeout);
            if (last.kind() != CallOutcome.Kind.TRANSIENT) {
                return last;
            }
        }
        return last;
    }

    private static boolean sleep(Duration wait, Instant deadline, AppClock clock) {
        if (clock.now().plus(wait).isAfter(deadline)) {
            return false;
        }
        try {
            Thread.sleep(wait.toMillis());
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
