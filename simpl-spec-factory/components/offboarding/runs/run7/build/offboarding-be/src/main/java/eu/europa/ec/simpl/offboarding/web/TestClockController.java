package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.service.DomainClock;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** PUT and DELETE /test/clock on the management port, only with OFFBOARDING_TEST_CLOCK=true (E117). */
@RestController
@RequiredArgsConstructor
public class TestClockController {
    private final DomainClock clock;
    private final ProblemWriter problems;

    @PutMapping("/test/clock")
    public ResponseEntity<Object> set(@RequestBody(required = false) Map<String, Object> body, HttpServletRequest req) {
        if (!clock.testClockEnabled()) {
            return problems.entity(req, ProblemType.RESOURCE_NOT_FOUND, "The path does not exist");
        }
        try {
            Object instant = body == null ? null : body.get("instant");
            clock.set(Instant.parse(String.valueOf(instant)));
            return ResponseEntity.ok(Map.of("instant", clock.now().toString()));
        } catch (DateTimeParseException e) {
            return problems.entity(req, ProblemType.INVALID_INPUT, "Member 'instant' must be an ISO 8601 instant");
        }
    }

    @DeleteMapping("/test/clock")
    public ResponseEntity<Object> reset(HttpServletRequest req) {
        if (!clock.testClockEnabled()) {
            return problems.entity(req, ProblemType.RESOURCE_NOT_FOUND, "The path does not exist");
        }
        clock.reset();
        return ResponseEntity.noContent().build();
    }
}
