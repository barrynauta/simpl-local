package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

/** Its context must close: a Bridge without environments would fail the work items of the other tests. */
@DirtiesContext
@TestPropertySource(properties = {"first-environment=", "second-environment="})
class NoEnvironmentTest extends BridgeTest {

    @Test
    @DisplayName("DOME-1/AC4: a deployment without DOME environments shows an empty list")
    void noEnvironments() {
        Answer answer = fm("GET", "/domeEnvironments", null).is(200);
        assertThat(answer.body().path("items").isArray()).isTrue();
        assertThat(answer.body().path("items")).isEmpty();
        fm("PUT", "/discoveryConfiguration", "{\"environment\":\"sandbox\"}").isProblem(422, "unknownEnvironment");
    }
}
