package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.common.testing.Jwts;
import eu.simpl.contract.common.testing.StubServer;
import eu.simpl.contract.common.text.Hashes;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Runs the Contract Manager against a real PostgreSQL, Kafka and MinIO, with in-process stubs for the neighbours. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationBase {
    static final String PG =
            "postgres:16-alpine@sha256:e7642ac3e515e24afb33f63eb6a21f3326e4c0ae6110129f5ef206ee48502c93";
    static final String KAFKA =
            "apache/kafka:4.3.1@sha256:77e3df9054047a88b520d0cc46e16696d3b22022e1d580aeccd2632df6532837";
    static final String MINIO =
            "cgr.dev/chainguard/minio:latest@sha256:e4d7e793dd1057d6b5c1157100022f00b3f78ca562aded06e88a6c32f75cb9a6";
    public static final String KEY = "it-connector";
    public static final String UI_KEY = "it-ui-backend";
    public static final String MON_KEY = "it-monitoring";
    public static final String PLAIN_KEY = "it-plain";
    public static final String SELF = "did:web:participant.self.test";
    public static final String OTHER = "did:web:participant.counterparty.test";
    public static final String ISSUER = "did:web:issuer.provider.test";
    public static final String HR = "<table><tr><td>Resource</td><td>IT</td></tr></table>";
    public static final String HASH = Hashes.sha256(HR);
    public static final JsonMapper M = new JsonMapper();

    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer(DockerImageName.parse(PG).asCompatibleSubstituteFor("postgres"));
    static final KafkaContainer KAFKA_C =
            new KafkaContainer(DockerImageName.parse(KAFKA).asCompatibleSubstituteFor("apache/kafka"));

    @SuppressWarnings("resource")
    static final GenericContainer<?> MINIO_C = new GenericContainer<>(DockerImageName.parse(MINIO))
            .withCommand("server", "/data", "--address", ":9000")
            .withEnv("MINIO_ROOT_USER", "itminio")
            .withEnv("MINIO_ROOT_PASSWORD", "itminio-secret")
            .withExposedPorts(9000)
            .waitingFor(Wait.forListeningPort());

    public static final StubServer STUB = new StubServer();
    static final HttpClient HTTP =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    static {
        POSTGRES.start();
        KAFKA_C.start();
        MINIO_C.start();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        r.add("spring.kafka.bootstrap-servers", KAFKA_C::getBootstrapServers);
        r.add("app.minio.endpoint", () -> "http://" + MINIO_C.getHost() + ":" + MINIO_C.getMappedPort(9000));
        r.add("app.minio.access-key", () -> "itminio");
        r.add("app.minio.secret-key", () -> "itminio-secret");
        String s = STUB.url();
        r.add("app.urls.connector", () -> s + "/connector");
        r.add("app.urls.vc-issuer", () -> s + "/vc-issuer");
        r.add("app.urls.signer", () -> s + "/signer");
        r.add("app.urls.wallet", () -> s + "/wallet");
        r.add("app.urls.counterparty", () -> s + "/counterparty");
        r.add("app.urls.consent", () -> s + "/consent");
        r.add("app.urls.consent-ui", () -> "http://consent-ui.test");
        r.add("app.urls.participants", () -> s + "/participants");
        r.add("app.urls.ui-backend", () -> s + "/ui");
        r.add("app.ui-api-key", () -> "it-ui-key");
        r.add("app.counterparty-api-key", () -> "it-counterparty");
        r.add("app.keys.connector", () -> KEY);
        r.add("app.keys.ui-backend", () -> UI_KEY);
        r.add("app.keys.monitoring", () -> MON_KEY);
        r.add("app.keys.plain", () -> PLAIN_KEY);
        r.add("app.security.jwk-set-uri", () -> s + "/jwks");
        r.add("app.security.issuer", () -> Jwts.ISSUER);
        r.add("app.security.audience", () -> Jwts.AUDIENCE);
        r.add("app.http.read-timeout", () -> "PT1S");
        r.add("app.http.breaker-open", () -> "PT2S");
        r.add("app.establishment-timeout", () -> "PT1H");
        r.add("app.establishment-timeout-cron", () -> "-");
        r.add("app.retry-base", () -> "PT0.1S");
    }

    @LocalServerPort
    int port;

    @Autowired
    protected JdbcClient jdbc;

    @BeforeEach
    void defaultStubs() {
        STUB.reset();
        stubsOk();
    }

    public static void stubsOk() {
        STUB.on("GET", "/jwks", 200, Jwts.jwks());
        STUB.on("POST", "/connector/signed/.+/(true|false)", 200, "{}");
        STUB.on("POST", "/connector/notifications/.+", 200, "{}");
        STUB.on(
                "POST",
                "/vc-issuer/credentials",
                c -> StubServer.Reply.json(201, issueVc(c.body()).toString()));
        STUB.on("GET", "/vc-issuer/credentials/status", 200, "{\"status\":\"ACTIVE\"}");
        STUB.on(
                "POST",
                "/signer/signatures",
                c -> StubServer.Reply.json(200, signVc(M.readTree(c.body())).toString()));
        STUB.on("POST", "/signer/signatures/validation", 200, "{\"result\":\"VALID\"}");
        STUB.on("POST", "/wallet/credentials", 201, "{}");
        STUB.on("POST", "/counterparty/usageContracts/.+/lifecycleMessages", 200, "{}");
        STUB.on("GET", "/consent/consentAssertions", 200, "[]");
        STUB.on("GET", "/participants/participants/.+", 200, "{\"email\":\"consumer@example.test\"}");
        STUB.on("POST", "/ui/contractOffers/.+", 201, "{\"offerUrl\":\"http://frontend.test/contractOffers/x\"}");
    }

    static ObjectNode issueVc(String request) {
        JsonNode req = M.readTree(request);
        ObjectNode vc = M.createObjectNode();
        vc.putArray("@context").add("https://www.w3.org/ns/credentials/v2");
        vc.put("id", "urn:uuid:" + UUID.randomUUID());
        vc.putArray("type").add("VerifiableCredential");
        vc.put("issuer", ISSUER);
        vc.put("validFrom", Instant.now().minusSeconds(5).toString());
        vc.put("validUntil", Instant.now().plusSeconds(86400 * 365).toString());
        vc.set("credentialSubject", req.get("credentialSubject"));
        return vc;
    }

    static ObjectNode signVc(JsonNode vc) {
        ObjectNode s = ((ObjectNode) vc).deepCopy();
        s.putObject("proof")
                .put("type", "DataIntegrityProof")
                .put("created", Instant.now().toString());
        return s;
    }

    /** A signed usage contract VC for a subject, as the other party would send it. */
    public static ObjectNode vc(
            String negotiationId,
            String assetId,
            String providerId,
            String consumerId,
            String offerHash,
            String agreementId) {
        ObjectNode subject = M.createObjectNode();
        subject.put("contractNegotiationId", negotiationId);
        subject.put("assetId", assetId);
        subject.put("providerId", providerId);
        subject.put("consumerId", consumerId);
        subject.put("offerHash", offerHash);
        if (agreementId != null) {
            subject.put("contractAgreementId", agreementId);
        }
        ObjectNode req = M.createObjectNode();
        req.set("credentialSubject", subject);
        return signVc(issueVc(req.toString()));
    }

    /** An HTTP answer. */
    public record Resp(int status, String body, HttpResponse<String> raw) {
        public JsonNode json() {
            return M.readTree(body);
        }

        public String text(String field) {
            JsonNode n = json().get(field);
            return n == null || n.isNull() ? null : n.asString();
        }

        public String type() {
            return text("type");
        }
    }

    public Resp send(String method, String path, String body, String... headers) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .timeout(Duration.ofSeconds(30));
            if (headers.length > 0) {
                b.headers(headers);
            }
            b.method(
                    method,
                    body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
            HttpResponse<String> r = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
            return new Resp(r.statusCode(), r.body(), r);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public Resp connector(String method, String path, String body) {
        return body == null
                ? send(method, "/contract/v1" + path, null, "X-Api-Key", KEY)
                : send(method, "/contract/v1" + path, body, "X-Api-Key", KEY, "Content-Type", "application/json");
    }

    public Resp user(String method, String path, String body, String... roles) {
        String token = Jwts.token("it-user", roles);
        return body == null
                ? send(method, "/contract/v1" + path, null, "Authorization", "Bearer " + token)
                : send(
                        method,
                        "/contract/v1" + path,
                        body,
                        "Authorization",
                        "Bearer " + token,
                        "Content-Type",
                        "application/json");
    }

    public Resp writer(String method, String path, String body) {
        return user(method, path, body, "CONTRACT_READ", "CONTRACT_WRITE");
    }

    public JsonNode details(String id) {
        return writer("GET", "/usageContracts/" + id, null).json();
    }

    public JsonNode await(String id, Predicate<JsonNode> condition) {
        long end = System.currentTimeMillis() + 15000;
        JsonNode last = null;
        while (System.currentTimeMillis() < end) {
            last = details(id);
            if (condition.test(last)) {
                return last;
            }
            sleep(100);
        }
        throw new AssertionError("condition not reached for " + id + ": " + last);
    }

    public List<StubServer.Call> awaitCalls(String pathRegex, int n) {
        long end = System.currentTimeMillis() + 15000;
        while (System.currentTimeMillis() < end) {
            List<StubServer.Call> c = STUB.calls(pathRegex);
            if (c.size() >= n) {
                return c;
            }
            sleep(100);
        }
        throw new AssertionError("expected " + n + " calls to " + pathRegex + " but got "
                + STUB.calls(pathRegex).size());
    }

    public static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static String id() {
        return UUID.randomUUID().toString();
    }

    // ---- flow helpers ----

    /** A Provider-side record in CREATED; answers {negotiationId, agreementId, definitionId, assetId}. */
    public String[] providerCreated() {
        String pn = id();
        String ca = id();
        String cd = "def-" + id();
        String asset = "asset-" + id();
        Resp r = connector(
                "POST", "/credentials/agreements/" + ca + "/definitions/" + cd + "/create", createBody(pn, asset));
        assertThat(r.status()).as(r.body()).isEqualTo(201);
        return new String[] {pn, ca, cd, asset};
    }

    public static String createBody(String pn, String asset) {
        return "{\"contractNegotiationId\":\"" + pn + "\",\"assetId\":\"" + asset + "\",\"providerId\":\"" + SELF
                + "\",\"consumerId\":\"" + OTHER + "\",\"humanReadable\":\"" + HR + "\",\"hash\":\"" + HASH
                + "\",\"resourceName\":\"Weather data\",\"providerName\":\"Provider One\",\"consumerName\":\"Consumer One\"}";
    }

    /** A Provider-side record signed by the Provider (FINALIZING, providerSignatureDate set). */
    public String[] providerSigned() {
        String[] p = providerCreated();
        Resp v = connector(
                "PUT",
                "/verifications/" + p[0],
                vc(p[0], p[3], SELF, OTHER, HASH, null).toString());
        assertThat(v.status()).as(v.body()).isEqualTo(200);
        await(p[0], d -> d.has("providerSignatureDate"));
        return p;
    }

    /** A Provider-side usage contract FINALIZED and ACTIVE. */
    public String[] providerActive() {
        String[] p = providerSigned();
        Resp s = connector(
                "PATCH", "/agreements/" + p[1] + "/definitions/" + p[2] + "/status", "{\"status\":\"FINALIZED\"}");
        assertThat(s.status()).as(s.body()).isEqualTo(200);
        return p;
    }

    /** A Consumer-side record with the offer received (CREATED); answers {negotiationId, agreementId, assetId}. */
    public String[] consumerOffer() {
        String cn = id();
        String ca = id();
        String asset = "asset-" + id();
        Resp r = connector("POST", "/contractOffers/" + cn, offerBody(asset, ca));
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        return new String[] {cn, ca, asset};
    }

    public static String offerBody(String asset, String ca) {
        return "{\"humanReadable\":\"" + HR + "\",\"hash\":\"" + HASH + "\",\"assetId\":\"" + asset
                + "\",\"providerId\":\"" + OTHER + "\",\"consumerId\":\"" + SELF + "\",\"contractAgreementId\":\"" + ca
                + "\",\"resourceName\":\"Weather data\",\"providerName\":\"Provider Two\"}";
    }

    /** A Consumer-side record accepted (FINALIZING). */
    public String[] consumerAccepted() {
        String[] c = consumerOffer();
        Resp a = send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/accept", null, "X-Api-Key", UI_KEY);
        assertThat(a.status()).as(a.body()).isEqualTo(200);
        return c;
    }

    /** A Consumer-side usage contract FINALIZED and ACTIVE. */
    public String[] consumerActive() {
        String[] c = consumerAccepted();
        Resp v = connector(
                "PUT",
                "/verifications/" + c[0],
                vc(c[0], c[2], OTHER, SELF, HASH, c[1]).toString());
        assertThat(v.status()).as(v.body()).isEqualTo(200);
        await(c[0], d -> "FINALIZED".equals(d.get("establishmentStatus").asString()));
        return c;
    }
}
