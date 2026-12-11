package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.service.ContextPropagation;
import eu.europa.ec.simpl.offboarding.service.Deadline;
import eu.europa.ec.simpl.offboarding.service.NeighbourException;
import eu.europa.ec.simpl.offboarding.service.NeighbourException.Kind;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/** Bounds one call by the call timeout and the deadline; a call over time is a timeout (transient). */
public class TimeBox {
    private final ExecutorService executor;
    private final Duration callTimeout;

    public TimeBox(ExecutorService executor, Duration callTimeout) {
        this.executor = executor;
        this.callTimeout = callTimeout;
    }

    public <T> T call(Deadline deadline, String what, Supplier<T> call) {
        Duration limit = deadline.forCall(callTimeout);
        if (limit.isZero()) {
            throw new NeighbourException(Kind.TRANSIENT, 0, what + ": deadline reached");
        }
        CompletableFuture<T> future = CompletableFuture.supplyAsync(ContextPropagation.wrap(call), executor);
        try {
            return future.get(limit.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new NeighbourException(Kind.TRANSIENT, 0, what + ": timeout", e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof NeighbourException ne) {
                throw ne;
            }
            throw new NeighbourException(Kind.TRANSIENT, 0, what + ": " + e.getCause(), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NeighbourException(Kind.TRANSIENT, 0, what + ": interrupted", e);
        }
    }
}
