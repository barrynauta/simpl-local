package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import java.time.Instant;
import java.util.Map;
import org.springframework.boot.actuate.endpoint.web.annotation.ControllerEndpoint;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * The test clock (E117): with OFFBOARDING_TEST_CLOCK true the management port pins the service
 * clock to an instant at PUT /test/clock, which then advances in real time, or returns it to the
 * system clock at DELETE /test/clock. A controller endpoint so the HTTP verbs are PUT and DELETE
 * (actuator @WriteOperation would be POST).
 */
@ControllerEndpoint(id = "test")
@RestController
@ConditionalOnProperty(name = "offboarding.test-clock", havingValue = "true")
public class TestClockEndpoint {

    private final DomainClock clock;

    public TestClockEndpoint(DomainClock clock) {
        this.clock = clock;
    }

    @PutMapping("/clock")
    public void setClock(@RequestBody Map<String, String> body) {
        clock.setFixed(Instant.parse(body.get("instant")));
    }

    @DeleteMapping("/clock")
    public void clearClock() {
        clock.clearFixed();
    }
}
