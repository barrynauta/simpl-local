package eu.europa.ec.simpl.onboarding.jobs;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.onboarding.support.IntegrationTest;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The job counters exist from the start, at 0, before any job has run. They are not served over HTTP (D56). */
class JobMetricsTest extends IntegrationTest {

    @Autowired
    MeterRegistry registry;

    @Test
    void countersAreRegisteredAtZero() {
        SimpleMeterRegistry fresh = new SimpleMeterRegistry();
        new Jobs(null, null, fresh);
        assertThat(fresh.find("onboarding.job.items").counters()).hasSize(8);
        fresh.find("onboarding.job.items")
                .counters()
                .forEach(c -> assertThat(c.count()).isZero());
        assertThat(fresh.find("onboarding.job.items")
                        .tags("job", "expiry", "outcome", "failed")
                        .counter())
                .isNotNull();
    }

    @Test
    void countersAreInTheApplicationRegistryButNoMetricsEndpointIsServed() throws Exception {
        assertThat(registry.find("onboarding.job.items").counters()).hasSize(8);
        // D56: no metrics endpoint
        call(org.springframework.http.HttpMethod.GET, "/actuator/metrics", null, null, 404);
    }
}
