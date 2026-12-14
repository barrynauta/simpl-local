package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.config.DomainClock;
import eu.europa.ec.simpl.offboarding.domain.ApiProblem;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * The test clock of E117 and E120, on the management port only and only when OFFBOARDING_TEST_CLOCK is true.
 * It moves domain time (expiry, timestamps); call timeouts and waits keep the real clock.
 */
@RestController
public class TestClockController {

    private final DomainClock clock;
    private final int managementPort;

    public TestClockController(DomainClock clock, ManagementPort managementPort) {
        this.clock = clock;
        this.managementPort = managementPort.port();
    }

    @GetMapping("/test/clock")
    public Map<String, String> get(HttpServletRequest request) {
        guard(request);
        return Map.of("instant", clock.instant().toString());
    }

    @PutMapping("/test/clock")
    public Map<String, String> set(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        guard(request);
        Object value = body == null ? null : body.get("instant");
        if (!(value instanceof String text)) {
            throw ApiProblem.invalidInput("The member instant is required.");
        }
        try {
            clock.set(Instant.parse(text));
        } catch (DateTimeParseException e) {
            throw ApiProblem.invalidInput("The member instant is not an RFC 3339 instant.");
        }
        return Map.of("instant", clock.instant().toString());
    }

    @DeleteMapping("/test/clock")
    public ResponseEntity<Void> reset(HttpServletRequest request) {
        guard(request);
        clock.reset();
        return ResponseEntity.noContent().build();
    }

    private void guard(HttpServletRequest request) {
        if (!clock.settable() || request.getLocalPort() != managementPort) {
            throw ApiProblem.notFound("There is no resource at this path.");
        }
    }
}
