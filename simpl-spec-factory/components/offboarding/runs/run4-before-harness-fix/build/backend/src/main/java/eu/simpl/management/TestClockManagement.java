package eu.simpl.management;

import eu.simpl.offboarding.config.DomainClock;

import eu.simpl.offboarding.observability.Json;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;
import org.springframework.boot.actuate.autoconfigure.web.ManagementContextConfiguration;
import org.springframework.boot.actuate.autoconfigure.web.ManagementContextType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/**
 * The test clock on the management port (E117): PUT /test/clock {"instant": ...} and DELETE /test/clock.
 * Only with OFFBOARDING_TEST_CLOCK=true; the management port is not published outside the stack in production.
 */
@ManagementContextConfiguration(value = ManagementContextType.CHILD, proxyBeanMethods = false)
@ConditionalOnProperty(name = "offboarding.test-clock", havingValue = "true")
public class TestClockManagement {

    /** The two operations. */
    @RestController
    public static class TestClockController {
        private final DomainClock clock;

        public TestClockController(DomainClock clock) {
            this.clock = clock;
        }

        @PutMapping("/test/clock")
        public ResponseEntity<Map<String, String>> set(@RequestBody(required = false) String body) {
            JsonNode node = Json.parse(body);
            try {
                Instant instant = Instant.parse(node.path("instant").asString());
                clock.set(instant);
                return ResponseEntity.ok(Map.of("instant", clock.now().toString()));
            } catch (DateTimeParseException | NullPointerException e) {
                return ResponseEntity.badRequest().body(Map.of("detail", "Member 'instant' must be an ISO 8601 instant"));
            }
        }

        @DeleteMapping("/test/clock")
        public ResponseEntity<Void> reset() {
            clock.reset();
            return ResponseEntity.noContent().build();
        }
    }
}
