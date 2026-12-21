package eu.simpl.contract.common;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.time.Duration;

/**
 * The breaker settings of D32, D59, D62 and D64: 50 % failures over the last 10 calls, open for the configured time,
 * one call in half-open; only NeighbourFailure (5xx, timeout, connection) counts, never a 4xx.
 */
public class CircuitBreakers {

    private final CircuitBreakerRegistry registry;

    public CircuitBreakers(Duration openTime) {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)
                .minimumNumberOfCalls(10)
                .failureRateThreshold(50)
                .waitDurationInOpenState(openTime)
                .permittedNumberOfCallsInHalfOpenState(1)
                .automaticTransitionFromOpenToHalfOpenEnabled(false)
                .recordException(e -> e instanceof NeighbourFailure)
                .build();
        this.registry = CircuitBreakerRegistry.of(config);
    }

    public CircuitBreaker breaker(String name) {
        return registry.circuitBreaker(name);
    }
}
