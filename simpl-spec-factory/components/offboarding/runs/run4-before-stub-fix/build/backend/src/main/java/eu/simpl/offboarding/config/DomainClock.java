package eu.simpl.offboarding.config;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Component;

/**
 * The one clock of the domain time (requestedAt, expiresAt, the expiry job, working days). With
 * OFFBOARDING_TEST_CLOCK=true the management port can set it; it then advances in real time from the set
 * instant (E117). Token validation never uses it (E120).
 */
@Component
public class DomainClock {

    private final AtomicReference<Duration> offset = new AtomicReference<>(Duration.ZERO);

    public Instant now() {
        return Instant.now().plus(offset.get());
    }

    public void set(Instant instant) {
        offset.set(Duration.between(Instant.now(), instant));
    }

    public void reset() {
        offset.set(Duration.ZERO);
    }
}
