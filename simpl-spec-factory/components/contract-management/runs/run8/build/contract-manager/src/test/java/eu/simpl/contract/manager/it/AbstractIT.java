package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.common.Hashes;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Starts the Contract Manager against the shared containers. All test classes share one Spring context. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIT {

    public static final String CONNECTOR = "k-connector";
    public static final String UI_BACKEND = "k-ui-backend";
    public static final String MONITORING = "k-monitoring";
    public static final String PLAIN = "k-plain";
    public static final String SELF = "did:web:participant.self.test";
    public static final String OTHER = "did:web:participant.counterparty.test";
    public static final String ISSUER = "did:web:issuer.provider.test";
    public static final String BASE = "/contract/v1";

    @LocalServerPort
    int port;

    @Autowired
    protected JdbcClient jdbc;

    protected Http http;
    protected Stubs stubs;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        String s = Infrastructure.stubs();
        r.add("spring.datasource.url", Infrastructure.POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", Infrastructure.POSTGRES::getUsername);
        r.add("spring.datasource.password", Infrastructure.POSTGRES::getPassword);
        r.add("spring.kafka.bootstrap-servers", Infrastructure.KAFKA::getBootstrapServers);
        r.add("contract.security.jwk-set-uri", TestTokens::jwksUrl);
        r.add("contract.security.issuer", () -> TestTokens.ISSUER);
        r.add("contract.security.audience", () -> TestTokens.AUDIENCE);
        r.add("contract.breaker.open-seconds", () -> "2");
        r.add("contract.http.read-timeout", () -> "PT1.5S");
        r.add("contract.keys.connector", () -> CONNECTOR);
        r.add("contract.keys.ui-backend", () -> UI_BACKEND);
        r.add("contract.keys.monitoring", () -> MONITORING);
        r.add("contract.keys.plain", () -> PLAIN);
        r.add("contract.ui-api-key", () -> "k-ui");
        r.add("contract.counterparty-api-key", () -> "k-counterparty");
        r.add("contract.participant-id", () -> SELF);
        for (String prefix : Stubs.PREFIXES) {
            String property =
                    switch (prefix) {
                        case "participants" -> "participants";
                        default -> prefix;
                    };
            r.add("contract.urls." + property, () -> s + "/" + prefix);
        }
        r.add("contract.trusted-issuers", () -> ISSUER + ",did:web:issuer.consumer.test");
        r.add("contract.establishment-timeout", () -> "PT1H");
        r.add("contract.establishment-timeout-cron", () -> "-");
        r.add("contract.documents.endpoint", Infrastructure::minio);
        r.add("contract.documents.access-key", () -> "test-minio");
        r.add("contract.documents.secret-key", () -> "test-minio-secret");
    }

    @BeforeEach
    void connect() {
        http = new Http("http://localhost:" + port);
        stubs = new Stubs(Infrastructure.stubs());
        stubs.reset();
    }

    protected static String newId() {
        return "neg-" + UUID.randomUUID();
    }

    protected static String html(String text) {
        return "<p>" + text + "</p>";
    }

    /** Provider side: existence check and create through the connector key. */
    protected Map<String, Object> createBody(
            String negotiationId, String asset, String consumer, String humanReadable) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("contractNegotiationId", negotiationId);
        body.put("contractOfferId", "offer-" + negotiationId);
        body.put("assetId", asset);
        body.put("resourceName", "Resource " + asset);
        body.put("providerId", SELF);
        body.put("providerName", "Provider");
        body.put("consumerId", consumer);
        body.put("consumerName", "Consumer");
        body.put("humanReadable", humanReadable);
        body.put("hash", Hashes.sha256Hex(humanReadable));
        return body;
    }

    protected Http.Response existenceCheck(String negotiationId, String asset, String consumer) {
        return http.post(BASE + "/agreements/" + negotiationId + "/search")
                .key(CONNECTOR)
                .json(Map.of("consumerId", consumer, "assetId", asset))
                .send();
    }

    protected Http.Response create(UUID agreement, String negotiationId, String asset, String consumer) {
        return http.post(BASE + "/credentials/agreements/" + agreement + "/definitions/def-1/create")
                .key(CONNECTOR)
                .json(createBody(negotiationId, asset, consumer, html("Terms " + agreement)))
                .send();
    }

    /** Provider record in CREATED. */
    protected String providerCreated(UUID agreement, String asset) {
        String id = newId();
        assertThat(existenceCheck(id, asset, OTHER).status()).isEqualTo(200);
        assertThat(create(agreement, id, asset, OTHER).status()).isEqualTo(201);
        return id;
    }

    protected Map<String, Object> offerBody(UUID agreement, String asset, String humanReadable) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("humanReadable", humanReadable);
        body.put("hash", Hashes.sha256Hex(humanReadable));
        body.put("assetId", asset);
        body.put("resourceName", "Resource " + asset);
        body.put("providerId", SELF);
        body.put("providerName", "Provider");
        body.put("consumerId", OTHER);
        body.put("consumerName", "Me");
        body.put("contractAgreementId", agreement.toString());
        return body;
    }

    /** Consumer record in CREATED (offer presented to the UI stub). */
    protected String consumerOffer(UUID agreement, String asset) {
        String id = newId();
        Http.Response r = http.post(BASE + "/contractOffers/" + id)
                .key(CONNECTOR)
                .json(offerBody(agreement, asset, html("Terms " + agreement)))
                .send();
        assertThat(r.status()).as(r.toString()).isEqualTo(200);
        return id;
    }

    protected Http.Response decide(String id, String operation) {
        return http.patch(BASE + "/contractOffers/" + id + "/" + operation)
                .key(UI_BACKEND)
                .send();
    }

    protected Http.Response details(String id) {
        return http.get(BASE + "/usageContracts/" + id)
                .bearer(TestTokens.writer())
                .send();
    }

    protected static void await(String what, BooleanSupplier condition) {
        Instant end = Instant.now().plus(Duration.ofSeconds(20));
        while (Instant.now().isBefore(end)) {
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        throw new AssertionError("Timed out waiting for " + what);
    }

    protected String establishment(String id) {
        return jdbc.sql("select establishment_status from usage_contract where contract_negotiation_id = :id")
                .param("id", id)
                .query(String.class)
                .optional()
                .orElse(null);
    }

    protected String column(String id, String column) {
        return jdbc.sql("select " + column + "::text from usage_contract where contract_negotiation_id = :id")
                .param("id", id)
                .query(String.class)
                .optional()
                .orElse(null);
    }
}
