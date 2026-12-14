package eu.europa.ec.simpl.offboarding.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

/**
 * The single clock of the service (D159, E117). Every instant is truncated to microseconds, the
 * precision of PostgreSQL {@code timestamptz}. With the test clock enabled the management endpoint
 * may pin it to an instant; it then advances from that instant in real time.
 */
@Component
public class DomainClock {

    private volatile Instant fixedBase = null;
    private volatile Instant realBase = null;

    public Instant now() {
        Instant fixed = fixedBase;
        if (fixed != null) {
            Instant real = realBase;
            return fixed.plus(Duration.between(real, Instant.now())).truncatedTo(ChronoUnit.MICROS);
        }
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public void setFixed(Instant instant) {
        this.fixedBase = instant.truncatedTo(ChronoUnit.MICROS);
        this.realBase = Instant.now();
    }

    public void clearFixed() {
        this.fixedBase = null;
        this.realBase = null;
    }
}
