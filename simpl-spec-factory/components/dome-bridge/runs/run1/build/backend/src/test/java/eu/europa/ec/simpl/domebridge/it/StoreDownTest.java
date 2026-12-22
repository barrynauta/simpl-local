package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/** A Bridge that starts while PostgreSQL and OpenBao do not answer (D26). */
@TestPropertySource(
        properties = {
            "spring.datasource.hikari.jdbc-url=jdbc:postgresql://localhost:1/none?connectTimeout=1",
            "spring.datasource.hikari.connection-timeout=500",
            "spring.liquibase.enabled=false"
        })
class StoreDownTest extends BridgeTest {

    @Override
    @BeforeEach
    void cleanState() {
        LOGS.clear();
    }

    @Test
    @DisplayName("D26: without the store every operation that needs it gives 500, the others work")
    void storeDown() {
        fm("GET", "/domeEnvironments", null).is(200);
        fm("GET", "/discoveryConfiguration", null).isProblem(500, "internalError");
        fm("PUT", "/discoveryConfiguration", "{\"environment\":\"sandbox\"}").isProblem(500, "internalError");
        search("{}").isProblem(500, "internalError");
        call("qma1", "GET", "/searchScope", null).isProblem(500, "internalError");
        Answer answer = fm("POST", "/onboarding", REQUEST.formatted("sandbox")).isProblem(500, "internalError");
        assertThat(answer.http().body()).doesNotContain("postgres", "jdbc", "Exception");
        publish("svc-1", "1.0").isProblem(500, "internalError");
        fm("POST", "/onboarding", "{}").isProblem(400, "badRequest");
    }
}
