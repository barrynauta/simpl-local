package eu.simpl.contract.manager.it;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import eu.simpl.contract.common.FakeNeighbours;
import eu.simpl.contract.common.TextRules;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.domain.ValidationResult;
import eu.simpl.contract.manager.persistence.UsageContractRepository;
import eu.simpl.contract.manager.service.DocumentStore;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Base of the Contract Manager integration tests: a real PostgreSQL, fake neighbours, mocked Kafka and storage. */
@SpringBootTest
@org.springframework.test.context.ActiveProfiles("test")
@AutoConfigureMockMvc
public abstract class CmIntegrationTest {

    static final String CONNECTOR = "k-connector";
    static final String UI_BACKEND = "k-ui-backend";
    static final String MONITORING = "k-monitoring";
    static final String PLAIN = "k-plain";
    static final String API = "/contract/v1";
    static final String PROVIDER = "did:web:participant.counterparty.test";
    static final String SELF = "did:web:participant.self.test";
    static final String CONSUMER = "did:web:consumer.test";
    static final String HR = "<table><tr><td>Resource</td><td>XYZ</td></tr></table>";
    static final String HASH = TextRules.sha256Hex(HR);

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");
    static final FakeNeighbours FAKE;

    static {
        POSTGRES.start();
        try {
            FAKE = new FakeNeighbours();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        for (String n : new String[] {"connector", "vc-issuer", "signer", "wallet", "counterparty", "consent"}) {
            r.add("cm." + n + "-url", () -> FAKE.url(n));
        }
        r.add("cm.participant-directory-url", () -> FAKE.url("participants"));
        r.add("cm.contract-ui-url", () -> FAKE.url("contract-ui"));
        r.add("cm.consent-ui-url", () -> "http://consent-ui.test");
        r.add("cm.participant-id", () -> SELF);
        r.add("cm.api-key-connector", () -> CONNECTOR);
        r.add("cm.api-key-ui-backend", () -> UI_BACKEND);
        r.add("cm.api-key-monitoring", () -> MONITORING);
        r.add("cm.api-key-plain", () -> PLAIN);
        r.add("cm.retry-backoff", () -> "PT0.05S,PT0.05S,PT0.05S");
        r.add("cm.read-timeout", () -> "PT1S");
        r.add("cm.establishment-timeout-cron", () -> "-");
        r.add("cm.establishment-timeout", () -> "PT1H");
        r.add("cm.circuit-open", () -> "PT0.1S");
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    UsageContractRepository repository;

    @MockitoBean
    KafkaTemplate<String, byte[]> kafka;

    @MockitoBean
    DocumentStore documents;

    @BeforeEach
    void resetFakes() {
        FAKE.reset();
        when(kafka.send(any(ProducerRecord.class))).thenReturn(CompletableFuture.completedFuture(null));
    }

    static String id(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }

    static String uuid() {
        return UUID.randomUUID().toString();
    }

    static RequestPostProcessor writer() {
        return jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_CONTRACT_READ"),
                        new SimpleGrantedAuthority("ROLE_CONTRACT_WRITE"));
    }

    static RequestPostProcessor reader() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_CONTRACT_READ"));
    }

    static RequestPostProcessor norole() {
        return jwt();
    }

    static RequestPostProcessor key(String key) {
        return request -> {
            request.addHeader("X-Api-Key", key);
            return request;
        };
    }

    ResultActions call(MockHttpServletRequestBuilder builder, RequestPostProcessor auth, String json) throws Exception {
        if (json != null) {
            builder = builder.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(builder.with(auth));
    }

    ResultActions connectorPost(String path, String json) throws Exception {
        return call(post(API + path), key(CONNECTOR), json);
    }

    JsonNode body(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    String json(Object value) {
        return mapper.writeValueAsString(value);
    }

    // ---- scenario helpers ----

    String createBody(String negotiationId, String consumer, String asset) {
        return "{\"contractNegotiationId\":\"" + negotiationId + "\",\"assetId\":\"" + asset + "\",\"providerId\":\""
                + SELF + "\",\"consumerId\":\"" + consumer + "\",\"humanReadable\":\"" + HR + "\",\"hash\":\"" + HASH
                + "\",\"resourceName\":\"Weather data\",\"providerName\":\"Provider One\"}";
    }

    /** A Provider-side usage contract in CREATED; returns the agreement id. */
    String providerCreated(String negotiationId, String consumer, String asset) throws Exception {
        String agreement = uuid();
        connectorPost(
                        "/credentials/agreements/" + agreement + "/definitions/def-1/create",
                        createBody(negotiationId, consumer, asset))
                .andReturn();
        return agreement;
    }

    String offerBody(String agreement, String asset) {
        return "{\"humanReadable\":\"" + HR + "\",\"hash\":\"" + HASH + "\",\"assetId\":\"" + asset
                + "\",\"providerId\":\"" + PROVIDER + "\",\"consumerId\":\"" + SELF + "\",\"contractAgreementId\":\""
                + agreement + "\",\"resourceName\":\"Weather data\",\"providerName\":\"Provider One\"}";
    }

    /** A Consumer-side usage contract with an open offer. */
    void consumerOffer(String negotiationId, String agreement, String asset) throws Exception {
        connectorPost("/contractOffers/" + negotiationId, offerBody(agreement, asset))
                .andReturn();
    }

    /** A Consumer-side usage contract after accept (FINALIZING). */
    void consumerAccepted(String negotiationId, String agreement, String asset) throws Exception {
        consumerOffer(negotiationId, agreement, asset);
        call(patch(API + "/contractOffers/" + negotiationId + "/accept"), key(UI_BACKEND), null)
                .andReturn();
    }

    /** A usage contract VC over the subject, signed, as the fakes issue it. */
    String credential(String subjectJson) {
        String issued = FAKE.issue(new FakeNeighbours.Call(
                        "POST", "/", null, java.util.Map.of(), "{\"credentialSubject\":" + subjectJson + "}"))
                .body();
        return FAKE.sign(new FakeNeighbours.Call("POST", "/", null, java.util.Map.of(), issued))
                .body();
    }

    String subject(String negotiationId, String asset, String provider, String consumer, String hash) {
        return "{\"contractNegotiationId\":\"" + negotiationId + "\",\"assetId\":\"" + asset + "\",\"providerId\":\""
                + provider + "\",\"consumerId\":\"" + consumer + "\",\"offerHash\":\"" + hash + "\"}";
    }

    ResultActions verify(String negotiationId, String credential) throws Exception {
        return call(put(API + "/verifications/" + negotiationId), key(CONNECTOR), credential);
    }

    UsageContract await(String negotiationId, Predicate<UsageContract> done) throws InterruptedException {
        for (int i = 0; i < 200; i++) {
            UsageContract c = repository.find(negotiationId).orElseThrow();
            if (done.test(c)) {
                return c;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("condition not reached for " + negotiationId);
    }

    UsageContract awaitResult(String negotiationId) throws InterruptedException {
        return await(
                negotiationId,
                c -> c.getValidationResult() != null && c.getValidationResult() != ValidationResult.PENDING);
    }

    void awaitCalls(String prefix, String suffix, int count) throws InterruptedException {
        for (int i = 0; i < 200 && FAKE.calls(prefix, suffix).size() < count; i++) {
            Thread.sleep(25);
        }
    }

    ResultActions details(String negotiationId) throws Exception {
        return call(get(API + "/usageContracts/" + negotiationId), writer(), null);
    }
}
