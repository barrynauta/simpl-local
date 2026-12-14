package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Deadline;
import java.time.Duration;
import java.util.List;
import java.util.function.Function;

/**
 * Bounded retry for transient errors (ARCH-33, C7, D133): one call and a retry after each configured wait
 * (PT1S, PT2S), never past the deadline. Transient: a timeout, a connection error, 502, 503, 504.
 */
public class RetryPolicy {

    /** Sleeps between tries; a seam for tests. */
    public interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }

    private final Duration callTimeout;
    private final List<Duration> waits;
    private final Sleeper sleeper;

    public RetryPolicy(Duration callTimeout, List<Duration> waits, Sleeper sleeper) {
        this.callTimeout = callTimeout;
        this.waits = List.copyOf(waits);
        this.sleeper = sleeper;
    }

    public List<Duration> waits() {
        return waits;
    }

    public Duration callTimeout() {
        return callTimeout;
    }

    /**
     * Calls until a non-transient answer, the retries are spent or the deadline is reached.
     *
     * @param call one try, given its timeout; throws TransientCallException for a timeout or connection error
     * @param deadline the deadline of the work
     * @return the last answer
     * @throws NeighbourUnavailableException when no answer came at all
     */
    public HttpAnswer execute(Function<Duration, HttpAnswer> call, Deadline deadline) {
        HttpAnswer last = null;
        RuntimeException lastError = null;
        for (int attempt = 0; attempt <= waits.size(); attempt++) {
            if (attempt > 0 && !waitBefore(waits.get(attempt - 1), deadline)) {
                break;
            }
            if (deadline.expired()) {
                break;
            }
            try {
                last = call.apply(deadline.cap(callTimeout));
                lastError = null;
                if (!last.transientError()) {
                    return last;
                }
            } catch (TransientCallException e) {
                last = null;
                lastError = e;
            }
        }
        if (last != null) {
            return last;
        }
        throw new NeighbourUnavailableException("No answer after the retries", lastError);
    }

    private boolean waitBefore(Duration wait, Deadline deadline) {
        if (deadline.remaining().compareTo(wait) <= 0) {
            return false;
        }
        try {
            sleeper.sleep(wait);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** A try that ended in a timeout or a connection error. */
    public static class TransientCallException extends RuntimeException {
        public TransientCallException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
