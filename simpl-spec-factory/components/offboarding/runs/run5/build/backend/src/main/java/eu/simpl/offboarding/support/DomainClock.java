package eu.simpl.offboarding.support;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Component;

/** The one clock of the domain time (E117, E120); a test clock only when OFFBOARDING_TEST_CLOCK=true. */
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
