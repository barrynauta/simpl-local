package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * The per-agent circuit breaker (D147): opens after a configurable number of consecutive failed
 * calls (no time window), stays open for a fixed period, and one successful call resets the count.
 */
@Component
public class AgentCircuitBreaker {

    private final ConcurrentMap<String, AtomicInteger> failures = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Long> openUntil = new ConcurrentHashMap<>();
    private final OffboardingProperties props;

    public AgentCircuitBreaker(OffboardingProperties props) {
        this.props = props;
    }

    public boolean isOpen(String host) {
        Long until = openUntil.get(host);
        return until != null && System.currentTimeMillis() < until;
    }

    public void success(String host) {
        failures.remove(host);
        openUntil.remove(host);
    }

    public void failure(String host) {
        int count = failures.computeIfAbsent(host, h -> new AtomicInteger()).incrementAndGet();
        if (count >= props.getBreakerFailures()) {
            openUntil.put(
                    host, System.currentTimeMillis() + props.getBreakerOpen().toMillis());
            failures.remove(host);
        }
    }
}
