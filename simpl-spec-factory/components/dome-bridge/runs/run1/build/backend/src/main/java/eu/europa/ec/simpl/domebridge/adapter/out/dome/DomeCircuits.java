package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** One circuit per channel to DOME (AD-05, V23), and how long an open one still refuses calls. */
class DomeCircuits {

    private static final int ALL_CALLS = 100;

    private final Map<DomeChannel, CircuitBreaker> circuits = new EnumMap<>(DomeChannel.class);
    private final Map<DomeChannel, Instant> openUntil = new ConcurrentHashMap<>();
    private final Clock clock;

    DomeCircuits(DomeProperties.Circuit properties, Clock clock) {
        this.clock = clock;
        Duration open = Duration.ofSeconds(properties.openSeconds());
        for (DomeChannel channel : DomeChannel.values()) {
            CircuitBreaker circuit = CircuitBreaker.of(channel.circuitName(), config(properties, open));
            circuit.getEventPublisher().onStateTransition(event -> {
                if (event.getStateTransition().getToState() == CircuitBreaker.State.OPEN) {
                    openUntil.put(channel, clock.instant().plus(open));
                }
            });
            circuits.put(channel, circuit);
        }
    }

    CircuitBreaker of(DomeChannel channel) {
        return circuits.get(channel);
    }

    /** Whole seconds until the circuit lets a call through; at least 1. */
    int retryAfterSeconds(DomeChannel channel) {
        Instant until = openUntil.getOrDefault(channel, clock.instant());
        long millis = Duration.between(clock.instant(), until).toMillis();
        return (int) Math.max(1, Math.ceilDiv(millis, 1000L));
    }

    /** Opens after the given number of failures in a row; one call decides whether it closes again. */
    private static CircuitBreakerConfig config(DomeProperties.Circuit properties, Duration open) {
        return CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(properties.failureThreshold())
                .minimumNumberOfCalls(properties.failureThreshold())
                .failureRateThreshold(ALL_CALLS)
                .waitDurationInOpenState(open)
                .permittedNumberOfCallsInHalfOpenState(1)
                .recordExceptions(DomeException.Technical.class)
                .build();
    }
}
