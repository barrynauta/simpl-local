package eu.simpl.offboarding.web;

import eu.simpl.offboarding.config.AppClock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/** E117: the test clock on the management port, only with OFFBOARDING_TEST_CLOCK=true. */
@RestController
@ConditionalOnProperty(name = "offboarding.test-clock", havingValue = "true")
public class TestClockController {
    private final AppClock clock;

    public TestClockController(AppClock clock) {
        this.clock = clock;
    }

    @PutMapping("/test/clock")
    public ResponseEntity<Map<String, String>> set(@RequestBody Map<String, String> body) {
        try {
            clock.set(Instant.parse(body.get("instant")));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "instant must be an ISO 8601 instant"));
        }
        return ResponseEntity.ok(Map.of("instant", clock.now().toString()));
    }

    @DeleteMapping("/test/clock")
    public ResponseEntity<Void> reset() {
        clock.reset();
        return ResponseEntity.noContent().build();
    }
}
