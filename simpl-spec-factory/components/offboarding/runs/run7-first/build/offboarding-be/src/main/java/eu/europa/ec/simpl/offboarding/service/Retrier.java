package eu.europa.ec.simpl.offboarding.service;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

/**
 * The retry rule of A22 and D133: a transient failure is retried after each configured wait (1 s, then 2 s), never
 * past the deadline.
 */
public class Retrier {
    private final List<Duration> waits;

    public Retrier(List<Duration> waits) {
        this.waits = List.copyOf(waits);
    }

    public List<Duration> waits() {
        return waits;
    }

    public <T> T call(Supplier<T> call, Deadline deadline) {
        int attempt = 0;
        while (true) {
            try {
                return call.get();
            } catch (NeighbourException e) {
                if (e.kind() != NeighbourException.Kind.TRANSIENT || attempt >= waits.size()) {
                    throw e;
                }
                Duration wait = waits.get(attempt++);
                if (deadline.remaining().compareTo(wait) <= 0) {
                    throw e;
                }
                sleep(wait);
            }
        }
    }

    public void run(Runnable call, Deadline deadline) {
        call(
                () -> {
                    call.run();
                    return Boolean.TRUE;
                },
                deadline);
    }

    protected void sleep(Duration wait) {
        try {
            Thread.sleep(wait);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NeighbourException(NeighbourException.Kind.PERMANENT, 0, "interrupted", e);
        }
    }
}
