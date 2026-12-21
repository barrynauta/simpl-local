package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Started without a reachable store: the service is up, authenticates, and answers 500 for store work. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "spring.datasource.url=jdbc:postgresql://127.0.0.1:1/contract_manager",
            "spring.datasource.username=x",
            "spring.datasource.password=x",
            "spring.datasource.hikari.connection-timeout=1000",
            "spring.flyway.enabled=false",
            "contract.keys.connector=k-connector",
            "contract.keys.ui-backend=k-ui-backend",
            "contract.keys.monitoring=k-monitoring",
            "contract.counterparty-api-key=k-counterparty",
            "contract.participant-id=did:web:participant.self.test",
            "contract.establishment-timeout-cron=-",
            "spring.kafka.bootstrap-servers=127.0.0.1:1"
        })
class StoreDownIT {

    @LocalServerPort
    int port;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("contract.security.jwk-set-uri", TestTokens::jwksUrl);
        r.add("contract.security.issuer", () -> TestTokens.ISSUER);
        for (String prefix : Stubs.PREFIXES) {
            r.add("contract.urls." + prefix, () -> "http://127.0.0.1:1/" + prefix);
        }
        r.add("contract.documents.endpoint", () -> "http://127.0.0.1:1");
        r.add("contract.documents.access-key", () -> "x");
        r.add("contract.documents.secret-key", () -> "xxxxxxxx");
    }

    @Test
    void answersWithProblems() {
        Http http = new Http("http://localhost:" + port);
        assertThat(http.get("/contract/v1/usageContracts").send().status()).isEqualTo(401);
        Http.Response r = http.get("/contract/v1/usageContracts")
                .bearer(TestTokens.reader())
                .send();
        assertThat(r.status()).isEqualTo(500);
        assertThat(r.field("type")).startsWith("urn:problem-type:simpl:");
        Http.Response stats = http.get("/contract/v1/reporting/contractStatistics")
                .key("k-monitoring")
                .send();
        assertThat(stats.status()).isEqualTo(500);
        assertThat(http.get("/health").send().status()).isEqualTo(503);
    }
}
