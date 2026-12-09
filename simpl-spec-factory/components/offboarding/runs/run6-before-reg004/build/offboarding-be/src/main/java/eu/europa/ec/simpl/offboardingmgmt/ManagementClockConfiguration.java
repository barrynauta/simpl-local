package eu.europa.ec.simpl.offboardingmgmt;

import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import java.time.Instant;
import java.util.Map;
import org.springframework.boot.actuate.autoconfigure.web.ManagementContextConfiguration;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** The test clock on the management port (E117), only with OFFBOARDING_TEST_CLOCK=true. */
@ManagementContextConfiguration
public class ManagementClockConfiguration {

    @RestController
    public static class TestClockController {
        private final DomainClock clock;

        public TestClockController(DomainClock clock) {
            this.clock = clock;
        }

        @PutMapping("/test/clock")
        public ResponseEntity<Map<String, String>> set(@RequestBody Map<String, String> body) {
            if (!clock.testClockAllowed()) {
                return ResponseEntity.status(404).build();
            }
            try {
                clock.set(Instant.parse(body.get("instant")));
            } catch (RuntimeException e) {
                return ResponseEntity.badRequest().build();
            }
            return ResponseEntity.ok(Map.of("instant", clock.now().toString()));
        }

        @DeleteMapping("/test/clock")
        public ResponseEntity<Void> reset() {
            if (!clock.testClockAllowed()) {
                return ResponseEntity.status(404).build();
            }
            clock.reset();
            return ResponseEntity.noContent().build();
        }
    }
}
