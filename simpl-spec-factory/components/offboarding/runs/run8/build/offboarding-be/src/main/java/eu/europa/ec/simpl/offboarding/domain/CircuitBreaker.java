package eu.europa.ec.simpl.offboarding.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Circuit breaker per agent, keyed by tier2Fqdn (A34): opens after N consecutive failures (D147), stays open for
 * the configured time, and one success resets the count.
 */
public final class CircuitBreaker {

    private record State(int failures, Instant openUntil) {}

    private final int threshold;
    private final Duration openFor;
    private final Clock clock;
    private final Map<String, State> states = new ConcurrentHashMap<>();

    public CircuitBreaker(int threshold, Duration openFor, Clock clock) {
        this.threshold = threshold;
        this.openFor = openFor;
        this.clock = clock;
    }

    public boolean isOpen(String key) {
        State state = states.get(key);
        return state != null && state.openUntil() != null && clock.instant().isBefore(state.openUntil());
    }

    public void recordSuccess(String key) {
        states.remove(key);
    }

    public void recordFailure(String key) {
        states.compute(key, (k, old) -> {
            int failures = (old == null || isExpiredOpen(old) ? 0 : old.failures()) + 1;
            Instant openUntil = failures >= threshold ? clock.instant().plus(openFor) : null;
            return new State(failures, openUntil);
        });
    }

    private boolean isExpiredOpen(State state) {
        return state.openUntil() != null && !clock.instant().isBefore(state.openUntil());
    }
}
