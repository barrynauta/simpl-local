package eu.europa.ec.simpl.offboarding.client;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-agent circuit breaker keyed by tier2Fqdn (A34): opens after 5 consecutive failed calls (D147) for 60 seconds;
 * one successful call resets the count. What counts as a failure is D126.
 */
public class CircuitBreakers {
    private record State(int failures, Instant openUntil) {}

    private final ConcurrentHashMap<String, State> states = new ConcurrentHashMap<>();
    private final int threshold;
    private final Duration openFor;

    public CircuitBreakers(int threshold, Duration openFor) {
        this.threshold = threshold;
        this.openFor = openFor;
    }

    public boolean isOpen(String host) {
        State s = states.get(host);
        return s != null && s.openUntil() != null && Instant.now().isBefore(s.openUntil());
    }

    public void success(String host) {
        states.remove(host);
    }

    public void failure(String host) {
        states.compute(host, (h, s) -> {
            int n = (s == null || (s.openUntil() != null && !Instant.now().isBefore(s.openUntil())))
                    ? 1
                    : s.failures() + 1;
            return new State(n, n >= threshold ? Instant.now().plus(openFor) : null);
        });
    }
}
