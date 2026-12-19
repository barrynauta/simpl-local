package eu.simpl.contract.ui;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.common.testing.Jwts;
import eu.simpl.contract.common.testing.StubServer;
import eu.simpl.contract.common.text.Hashes;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The Contract UI backend against a real PostgreSQL and a stubbed Contract Manager (D3, D8, D15, D50). */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ContractUiIntegrationTest {
    static final PostgreSQLContainer PG = new PostgreSQLContainer(DockerImageName.parse(
                    "postgres:16-alpine@sha256:e7642ac3e515e24afb33f63eb6a21f3326e4c0ae6110129f5ef206ee48502c93")
            .asCompatibleSubstituteFor("postgres"));
    static final StubServer CM = new StubServer();
    static final HttpClient HTTP = HttpClient.newHttpClient();
    static final JsonMapper M = new JsonMapper();
    static final String KEY = "it-cm-key";
    static final String HR = "<p>Offer <b>terms</b></p>";
    static final String HASH = Hashes.sha256(HR);

    static {
        PG.start();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PG::getJdbcUrl);
        r.add("spring.datasource.username", PG::getUsername);
        r.add("spring.datasource.password", PG::getPassword);
        r.add("app.contract-manager-url", () -> CM.url() + "/contract/v1");
        r.add("app.contract-manager-api-key", () -> "it-ui-to-cm");
        r.add("app.keys.contract-manager", () -> KEY);
        r.add("app.security.jwk-set-uri", () -> CM.url() + "/jwks");
        r.add("app.security.issuer", () -> Jwts.ISSUER);
        r.add("app.security.audience", () -> Jwts.AUDIENCE);
        r.add("app.http.read-timeout", () -> "PT1S");
        r.add("app.http.breaker-open", () -> "PT2S");
        r.add("app.offer-timeout-cron", () -> "-");
        r.add("app.offer-timeout", () -> "PT1H");
    }

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    OfferTimeoutJob timeouts;

    @BeforeEach
    void stubs() {
        CM.reset();
        CM.on("GET", "/jwks", 200, Jwts.jwks());
        CM.on("PATCH", "/contract/v1/contractOffers/.+/(accept|reject)", 200, "{}");
    }

    record Resp(int status, String body, HttpResponse<String> raw) {
        JsonNode json() {
            return M.readTree(body);
        }
    }

    Resp send(String method, String path, String body, String... headers) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .timeout(Duration.ofSeconds(20));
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

    Resp create(String id, String body) {
        return send(
                "POST",
                "/contract-ui/v1/contractOffers/" + id,
                body,
                "X-Api-Key",
                KEY,
                "Content-Type",
                "application/json");
    }

    Resp user(String method, String path, String... roles) {
        return send(method, "/contract-ui/v1" + path, null, "Authorization", "Bearer " + Jwts.token("u", roles));
    }

    static String body() {
        return "{\"humanReadable\":\"" + HR + "\",\"hash\":\"" + HASH + "\",\"status\":\"CREATED\"}";
    }

    static String id() {
        return UUID.randomUUID().toString();
    }

    @Test
    void createReadAndList() {
        String id = id();
        Resp c = create(id, body());
        assertThat(c.status()).as(c.body()).isEqualTo(201);
        assertThat(c.json().get("offerUrl").asString()).isEqualTo("http://frontend.test/contractOffers/" + id);
        assertThat(create(id, body()).status()).isEqualTo(409);
        Resp g = user("GET", "/contractOffers/" + id, "CONTRACT_READ");
        assertThat(g.status()).isEqualTo(200);
        assertThat(g.json().get("humanReadable").asString()).isEqualTo(HR);
        assertThat(g.json().get("status").asString()).isEqualTo("CREATED");
        Resp l = user("GET", "/contractOffers?page=0&size=100", "CONTRACT_WRITE");
        assertThat(l.json().get("totalItems").asInt()).isPositive();
        assertThat(l.json().get("size").asInt()).isEqualTo(100);
        assertThat(user("GET", "/contractOffers?size=0", "CONTRACT_READ").status())
                .isEqualTo(400);
        assertThat(user("GET", "/contractOffers?size=1&size=2", "CONTRACT_READ").status())
                .isEqualTo(400);
        assertThat(user("GET", "/contractOffers?other=1", "CONTRACT_READ").status())
                .isEqualTo(400);
        assertThat(user("GET", "/contractOffers/" + id(), "CONTRACT_READ").status())
                .isEqualTo(404);
        assertThat(user("GET", "/contractOffers/a.b", "CONTRACT_READ").status()).isEqualTo(400);
        assertThat(user("GET", "/contractOffers").status()).isEqualTo(403);
        assertThat(send("GET", "/contract-ui/v1/contractOffers", null).status()).isEqualTo(401);
        assertThat(send(
                                "GET",
                                "/contract-ui/v1/contractOffers",
                                null,
                                "Authorization",
                                "Bearer " + Jwts.wrongAudience("u", "CONTRACT_READ"))
                        .status())
                .isEqualTo(401);
    }

    @Test
    void createValidation() {
        assertThat(create(
                                id(),
                                "{\"humanReadable\":\"<script>x</script>\",\"hash\":\""
                                        + Hashes.sha256("<script>x</script>") + "\"}")
                        .status())
                .isEqualTo(400);
        assertThat(create(id(), "{\"humanReadable\":\"" + HR + "\",\"hash\":\"" + "0".repeat(64) + "\"}")
                        .body())
                .contains("hash");
        assertThat(create(id(), "{\"humanReadable\":\"" + HR + "\",\"hash\":\"" + HASH + "\",\"status\":\"ACCEPTED\"}")
                        .status())
                .isEqualTo(400);
        assertThat(create(id(), "{\"humanReadable\":\"" + HR + "\",\"hash\":\"" + HASH + "\",\"x\":1}")
                        .status())
                .isEqualTo(400);
        assertThat(create(id(), "{\"humanReadable\":\"" + "a".repeat(1024 * 1024 + 1) + "\",\"hash\":\"" + HASH + "\"}")
                        .status())
                .isEqualTo(400);
        assertThat(create(id(), "[]").status()).isEqualTo(400);
        assertThat(send(
                                "POST",
                                "/contract-ui/v1/contractOffers/" + id(),
                                body(),
                                "X-Api-Key",
                                "wrong",
                                "Content-Type",
                                "application/json")
                        .status())
                .isEqualTo(401);
        assertThat(send("POST", "/contract-ui/v1/contractOffers/" + id(), body(), "Content-Type", "application/json")
                        .status())
                .isEqualTo(401);
        assertThat(send("POST", "/contract-ui/v1/contractOffers/" + id(), body(), "X-Api-Key", KEY)
                        .status())
                .isEqualTo(415);
        assertThat(send("PUT", "/contract-ui/v1/contractOffers/" + id(), body(), "X-Api-Key", KEY)
                        .status())
                .isEqualTo(405);
    }

    @Test
    void decisionsGoThroughTheContractManager() {
        String a = id();
        create(a, body());
        Resp ok = user("PATCH", "/contractOffers/" + a + "/ACCEPTED", "CONTRACT_WRITE");
        assertThat(ok.status()).as(ok.body()).isEqualTo(200);
        assertThat(ok.json().get("status").asString()).isEqualTo("ACCEPTED");
        StubServer.Call call =
                CM.calls("/contract/v1/contractOffers/" + a + "/accept").get(0);
        assertThat(call.header("X-Api-Key")).isEqualTo("it-ui-to-cm");
        assertThat(user("PATCH", "/contractOffers/" + a + "/REJECTED", "CONTRACT_WRITE")
                        .status())
                .isEqualTo(409);
        assertThat(user("PATCH", "/contractOffers/" + a + "/ACCEPTED", "CONTRACT_READ")
                        .status())
                .isEqualTo(403);
        assertThat(user("PATCH", "/contractOffers/" + a + "/DONE", "CONTRACT_WRITE")
                        .status())
                .isEqualTo(400);
        assertThat(user("PATCH", "/contractOffers/" + id() + "/ACCEPTED", "CONTRACT_WRITE")
                        .status())
                .isEqualTo(404);

        String r = id();
        create(r, body());
        assertThat(user("PATCH", "/contractOffers/" + r + "/REJECTED", "CONTRACT_WRITE")
                        .json()
                        .get("status")
                        .asString())
                .isEqualTo("REJECTED");
        assertThat(CM.calls("/contract/v1/contractOffers/" + r + "/reject")).hasSize(1);

        for (int status : new int[] {404, 409, 400}) {
            String x = id();
            create(x, body());
            CM.on("PATCH", "/contract/v1/contractOffers/" + x + "/accept", status, "{}");
            Resp f = user("PATCH", "/contractOffers/" + x + "/ACCEPTED", "CONTRACT_WRITE");
            assertThat(f.status()).isEqualTo(status == 400 ? 500 : status);
            assertThat(user("GET", "/contractOffers/" + x, "CONTRACT_READ")
                            .json()
                            .get("status")
                            .asString())
                    .isEqualTo("CREATED");
        }
        String slow = id();
        create(slow, body());
        CM.on("PATCH", "/contract/v1/contractOffers/" + slow + "/accept", c -> new StubServer.Reply(200, "{}", 1500));
        Resp t = user("PATCH", "/contractOffers/" + slow + "/ACCEPTED", "CONTRACT_WRITE");
        assertThat(t.status()).isEqualTo(500);
        assertThat(t.json().get("type").asString()).isEqualTo("urn:problem-type:simpl:internalServerError");
    }

    @Test
    void offerTimeoutGivesEveryOfferATurn() {
        String marker = "ot" + id().substring(0, 6);
        Timestamp old = Timestamp.from(Instant.now().minusSeconds(7200));
        for (int i = 0; i < 70; i++) {
            String id = marker + "-" + (i < 60 ? "fail" : "ok") + "-" + String.format("%02d", i);
            create(id, body());
            jdbc.sql("UPDATE contract_offer SET created_date = :t WHERE contract_negotiation_id = :id")
                    .param("t", Timestamp.from(old.toInstant().plusSeconds(i)))
                    .param("id", id)
                    .update();
        }
        CM.on("PATCH", "/contract/v1/contractOffers/" + marker + "-fail-.+/reject", 400, "{}");
        timeouts.run();
        long terminated = jdbc.sql(
                        "SELECT count(*) FROM contract_offer WHERE status = 'TERMINATED' AND contract_negotiation_id LIKE :m")
                .param("m", marker + "-ok-%")
                .query(Long.class)
                .single();
        assertThat(terminated).isEqualTo(10);
        assertThat(jdbc.sql(
                                "SELECT count(*) FROM contract_offer WHERE status = 'CREATED' AND contract_negotiation_id LIKE :m")
                        .param("m", marker + "-fail-%")
                        .query(Long.class)
                        .single())
                .isEqualTo(60);
        assertThat(send("GET", "/actuator/prometheus", null).body()).contains("contract_offer_timeouts");
    }

    @Test
    void publicEndpointsAndStoreFailure() {
        assertThat(send("GET", "/health", null).status()).isEqualTo(200);
        assertThat(send("GET", "/contract-ui/v1/health", null).status()).isEqualTo(200);
        assertThat(send("GET", "/contract-ui/v1/openapi.yaml", null).body()).contains("openapi:");
        assertThat(send("GET", "/contract-ui/v1/nothing", null, "X-Api-Key", KEY)
                        .status())
                .isEqualTo(404);
        String id = id();
        create(id, body());
        var docker = PG.getDockerClient();
        docker.pauseContainerCmd(PG.getContainerId()).exec();
        try {
            Resp r = user("GET", "/contractOffers/" + id, "CONTRACT_READ");
            assertThat(r.status()).isEqualTo(500);
            assertThat(r.body()).doesNotContain("SQL", "postgres");
            assertThat(send("GET", "/health", null).status()).isEqualTo(503);
        } finally {
            docker.unpauseContainerCmd(PG.getContainerId()).exec();
        }
        long end = System.currentTimeMillis() + 20000;
        int status = 0;
        while (System.currentTimeMillis() < end && status != 200) {
            status = user("GET", "/contractOffers/" + id, "CONTRACT_READ").status();
        }
        assertThat(status).isEqualTo(200);
    }
}
