package eu.europa.ec.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

/** The store-down backend (D30, store outage 503): starts without a database, health DOWN, API 503. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(
        properties = {
            "spring.datasource.url=jdbc:postgresql://store-unreachable.invalid:5432/onboarding",
            "spring.datasource.hikari.connection-timeout=1000",
            "spring.flyway.enabled=false",
            "spring.jpa.hibernate.ddl-auto=none",
            "onboarding.jobs-enabled=false"
        })
class StoreDownTest {

    @Value("${local.server.port}")
    int port;

    @Test
    void answers503AndReportsDown() {
        Http http = new Http(port);
        Http.Resp r = http.call("GET", "/v1/onboardingRequests", Http.notary(), null);
        assertThat(r.status()).isEqualTo(503);
        assertThat(r.json().get("type").asString()).isEqualTo("urn:problem-type:simpl:serviceUnavailable");
        assertThat(http.call("GET", "/actuator/health", null, null)
                        .json()
                        .get("status")
                        .asString())
                .isEqualTo("DOWN");
        assertThat(http.call("GET", "/actuator/health/liveness", null, null).status())
                .isEqualTo(200);
    }
}
