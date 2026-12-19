package eu.simpl.contract.ui.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.common.Hashes;
import eu.simpl.contract.ui.service.OfferTimeoutJob;
import java.util.Map;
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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ContractUiIT {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse(
                            "postgres:16-alpine@sha256:e7642ac3e515e24afb33f63eb6a21f3326e4c0ae6110129f5ef206ee48502c93")
                    .asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("contract_ui");
    static final String BASE = "/contract-ui/v1";
    static final String KEY = "k-contract-manager";

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        r.add("contract.security.jwk-set-uri", TestTokens::jwksUrl);
        r.add("contract.security.issuer", () -> TestTokens.ISSUER);
        r.add("contract.security.audience", () -> TestTokens.AUDIENCE);
        r.add("contract.ui-api-key", () -> KEY);
        r.add("contract.manager-api-key", () -> "k-ui-backend");
        r.add("contract.manager-url", FakeManager::url);
        r.add("contract.frontend-url", () -> "https://contracts.example.test/ui");
        r.add("contract.offer-timeout", () -> "PT1H");
        r.add("contract.offer-timeout-cron", () -> "-");
        r.add("contract.breaker.open-seconds", () -> "1");
        r.add("contract.http.read-timeout", () -> "PT1S");
    }

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    OfferTimeoutJob timeoutJob;

    Http http;

    @BeforeEach
    void setUp() {
        http = new Http("http://localhost:" + port);
        FakeManager.reset();
    }

    private static String newId() {
        return "neg-" + UUID.randomUUID();
    }

    private Http.Response present(String id, String html) {
        return http.post(BASE + "/contractOffers/" + id)
                .key(KEY)
                .json(Map.of("humanReadable", html, "hash", Hashes.sha256Hex(html), "status", "CREATED"))
                .send();
    }

    private String status(String id) {
        return jdbc.sql("select status from contract_offer where contract_negotiation_id = :id")
                .param("id", id)
                .query(String.class)
                .optional()
                .orElse(null);
    }

    @Test
    void presentListShowAndAccept() {
        String id = newId();
        Http.Response created = present(id, "<p>Terms</p>");
        assertThat(created.status()).as(created.toString()).isEqualTo(201);
        assertThat(created.field("offerUrl")).isEqualTo("https://contracts.example.test/ui/contractOffers/" + id);
        assertThat(present(id, "<p>Terms</p>").status()).isEqualTo(409);
        Http.Response list = http.get(BASE + "/contractOffers?page=0&size=100")
                .bearer(TestTokens.reader())
                .send();
        assertThat(list.status()).isEqualTo(200);
        assertThat(list.text()).contains(id);
        assertThat(list.json().get("totalItems").asInt()).isPositive();
        Http.Response one = http.get(BASE + "/contractOffers/" + id)
                .bearer(TestTokens.reader())
                .send();
        assertThat(one.field("status")).isEqualTo("CREATED");
        assertThat(one.field("humanReadable")).isEqualTo("<p>Terms</p>");
        assertThat(http.patch(BASE + "/contractOffers/" + id + "/ACCEPTED")
                        .bearer(TestTokens.reader())
                        .send()
                        .status())
                .isEqualTo(403);
        Http.Response accepted = http.patch(BASE + "/contractOffers/" + id + "/ACCEPTED")
                .bearer(TestTokens.writer())
                .send();
        assertThat(accepted.status()).as(accepted.toString()).isEqualTo(200);
        assertThat(accepted.field("status")).isEqualTo("ACCEPTED");
        assertThat(FakeManager.CALLS).containsExactly("PATCH /contract/v1/contractOffers/" + id + "/accept");
        assertThat(FakeManager.KEYS).containsExactly("k-ui-backend");
        assertThat(http.patch(BASE + "/contractOffers/" + id + "/REJECTED")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(409);
    }

    @Test
    void rejectAndManagerAnswers() {
        String id = newId();
        present(id, "<p>R</p>");
        FakeManager.status = 404;
        assertThat(http.patch(BASE + "/contractOffers/" + id + "/REJECTED")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(404);
        FakeManager.status = 409;
        assertThat(http.patch(BASE + "/contractOffers/" + id + "/REJECTED")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(409);
        FakeManager.status = 500;
        Http.Response down = http.patch(BASE + "/contractOffers/" + id + "/REJECTED")
                .bearer(TestTokens.writer())
                .send();
        assertThat(down.status()).isEqualTo(500);
        assertThat(down.field("detail")).isEqualTo("Contract Manager unavailable");
        assertThat(status(id)).isEqualTo("CREATED");
        FakeManager.status = 200;
        try {
            Thread.sleep(1200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        Http.Response rejected = http.patch(BASE + "/contractOffers/" + id + "/REJECTED")
                .bearer(TestTokens.writer())
                .send();
        assertThat(rejected.status()).as(rejected.toString()).isEqualTo(200);
        assertThat(status(id)).isEqualTo("REJECTED");
        assertThat(http.patch(BASE + "/contractOffers/" + newId() + "/REJECTED")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(404);
        assertThat(http.patch(BASE + "/contractOffers/" + id + "/MAYBE")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(400);
    }

    @Test
    void slowManagerTimesOut() {
        String id = newId();
        present(id, "<p>S</p>");
        FakeManager.delayMillis = 3000;
        Http.Response r = http.patch(BASE + "/contractOffers/" + id + "/ACCEPTED")
                .bearer(TestTokens.writer())
                .send();
        assertThat(r.status()).isEqualTo(500);
        assertThat(status(id)).isEqualTo("CREATED");
    }

    @Test
    void inputChecks() {
        String id = newId();
        assertThat(http.post(BASE + "/contractOffers/" + id)
                        .key(KEY)
                        .json(Map.of("humanReadable", "<p>x</p>", "hash", "0".repeat(64)))
                        .send()
                        .status())
                .isEqualTo(400);
        String script = "<script>x</script>";
        assertThat(present(id, script).status()).isEqualTo(400);
        assertThat(http.post(BASE + "/contractOffers/" + id)
                        .key(KEY)
                        .json(Map.of("hash", "x"))
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.post(BASE + "/contractOffers/" + id)
                        .key(KEY)
                        .json(Map.of("humanReadable", "<p>a</p>", "hash", Hashes.sha256Hex("<p>a</p>"), "extra", 1))
                        .send()
                        .status())
                .isEqualTo(400);
        String big = "<p>" + "a".repeat(1024 * 1024 + 1) + "</p>";
        assertThat(present(newId(), big).status()).isIn(400, 413);
        assertThat(http.post(BASE + "/contractOffers/" + id)
                        .bearer(TestTokens.writer())
                        .json(Map.of("humanReadable", "<p>a</p>", "hash", Hashes.sha256Hex("<p>a</p>")))
                        .send()
                        .status())
                .isEqualTo(401);
        assertThat(http.post(BASE + "/contractOffers/" + id).send().status()).isEqualTo(401);
        assertThat(http.get(BASE + "/contractOffers").send().status()).isEqualTo(401);
        assertThat(http.get(BASE + "/contractOffers")
                        .bearer(TestTokens.noRole())
                        .send()
                        .status())
                .isEqualTo(403);
        assertThat(http.get(BASE + "/contractOffers?size=101")
                        .bearer(TestTokens.reader())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(BASE + "/contractOffers?page=x")
                        .bearer(TestTokens.reader())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(BASE + "/contractOffers?bad=1")
                        .bearer(TestTokens.reader())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(BASE + "/contractOffers/" + newId())
                        .bearer(TestTokens.reader())
                        .send()
                        .status())
                .isEqualTo(404);
        assertThat(http.get(BASE + "/contractOffers/" + "%20bad")
                        .bearer(TestTokens.reader())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.call("DELETE", BASE + "/contractOffers")
                        .bearer(TestTokens.reader())
                        .send()
                        .status())
                .isEqualTo(405);
        assertThat(http.get(BASE + "/nowhere")
                        .bearer(TestTokens.reader())
                        .send()
                        .status())
                .isEqualTo(404);
        assertThat(http.get(BASE + "/contractOffers")
                        .bearer(TestTokens.reader())
                        .header("Accept", "text/csv")
                        .send()
                        .status())
                .isEqualTo(406);
        assertThat(http.post(BASE + "/contractOffers/" + id)
                        .key(KEY)
                        .raw("text/plain", "x".getBytes())
                        .send()
                        .status())
                .isEqualTo(415);
    }

    @Test
    void publicEndpoints() {
        assertThat(http.get("/health").send().status()).isEqualTo(200);
        assertThat(http.get(BASE + "/health").send().status()).isEqualTo(200);
        Http.Response openapi = http.get(BASE + "/openapi.yaml").send();
        assertThat(openapi.status()).isEqualTo(200);
        assertThat(openapi.text()).contains("version: 2.0.0");
        assertThat(http.get("/actuator/prometheus").send().status()).isEqualTo(200);
    }

    @Test
    void offerTimeoutEndsEveryDueOffer() {
        String[] ids = new String[130];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = newId();
            jdbc.sql("insert into contract_offer values (:id, '<p>t</p>', :h, 'CREATED', now() - interval '2 hours',"
                            + " now() - interval '2 hours')")
                    .param("id", ids[i])
                    .param("h", "a".repeat(64))
                    .update();
        }
        String settled = newId();
        jdbc.sql("insert into contract_offer values (:id, '<p>t</p>', :h, 'CREATED', now() - interval '3 hours',"
                        + " now() - interval '3 hours')")
                .param("id", settled)
                .param("h", "a".repeat(64))
                .update();
        String fresh = newId();
        present(fresh, "<p>fresh</p>");
        timeoutJob.runRound();
        for (String id : ids) {
            assertThat(status(id)).isEqualTo("TERMINATED");
        }
        assertThat(status(fresh)).isEqualTo("CREATED");
        assertThat(FakeManager.CALLS).allMatch(call -> call.endsWith("/reject"));

        String stays = newId();
        jdbc.sql("insert into contract_offer values (:id, '<p>t</p>', :h, 'CREATED', now() - interval '2 hours',"
                        + " now() - interval '2 hours')")
                .param("id", stays)
                .param("h", "a".repeat(64))
                .update();
        FakeManager.status = 500;
        timeoutJob.runRound();
        assertThat(status(stays)).isEqualTo("CREATED");
        FakeManager.status = 409;
        try {
            Thread.sleep(1200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        timeoutJob.scheduled();
        assertThat(status(stays)).isEqualTo("TERMINATED");
    }

    @Test
    void storeFailure() {
        String id = newId();
        present(id, "<p>store</p>");
        POSTGRES.getDockerClient().pauseContainerCmd(POSTGRES.getContainerId()).exec();
        try {
            Http.Response r = http.get(BASE + "/contractOffers/" + id)
                    .bearer(TestTokens.reader())
                    .send();
            assertThat(r.status()).isEqualTo(500);
            assertThat(r.field("detail")).isEqualTo("The data store is unavailable");
            assertThat(http.get("/health").send().status()).isEqualTo(503);
        } finally {
            POSTGRES.getDockerClient()
                    .unpauseContainerCmd(POSTGRES.getContainerId())
                    .exec();
        }
    }
}
