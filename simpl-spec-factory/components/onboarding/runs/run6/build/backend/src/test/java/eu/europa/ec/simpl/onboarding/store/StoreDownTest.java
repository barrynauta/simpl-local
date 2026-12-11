package eu.europa.ec.simpl.onboarding.store;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import eu.europa.ec.simpl.onboarding.support.IntegrationTest;
import eu.europa.ec.simpl.onboarding.support.Tokens;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The store goes away in the middle of an operation: every store failure answers 503 problem+json, including the
 * TransactionException raised at commit. Uses its own PostgreSQL container, which the test stops.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
class StoreDownTest {

    static final PostgreSQLContainer DB = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("onboarding")
            .withUsername("onboarding")
            .withPassword("test");

    static {
        DB.start();
        IntegrationTest.WIREMOCK.isRunning();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", DB::getJdbcUrl);
        r.add("spring.datasource.username", DB::getUsername);
        r.add("spring.datasource.password", DB::getPassword);
        r.add("spring.datasource.hikari.connection-timeout", () -> "1000");
        String base = "http://localhost:" + IntegrationTest.WIREMOCK.port();
        r.add("onboarding.dependencies.identity-provider-url", () -> base);
        r.add("onboarding.dependencies.security-attributes-provider-url", () -> base);
        r.add("onboarding.dependencies.read-timeout", () -> "PT20S");
        r.add("onboarding.keycloak.url", () -> base);
        r.add("onboarding.notification.apprise-url", () -> base + "/notify/");
        r.add("onboarding.job-initial-delay", () -> "PT1H");
        for (String job : new String[] {"expiry", "stuck", "retention", "account-deletion"}) {
            r.add("onboarding." + job + "-job-interval", () -> "PT1H");
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JsonMapper json;

    private MvcResult call(HttpMethod m, String path, String token, Object body) throws Exception {
        var b = request(m, path).header("Authorization", "Bearer " + token);
        if (body != null) {
            b.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(b).andReturn();
    }

    private JsonNode ok(MvcResult r) throws Exception {
        assertThat(r.getResponse().getStatus())
                .as(r.getResponse().getContentAsString())
                .isLessThan(300);
        return json.readTree(r.getResponse().getContentAsString());
    }

    private static void assertStoreDown(MvcResult r) throws Exception {
        assertThat(r.getResponse().getStatus()).isEqualTo(503);
        assertThat(r.getResponse().getContentType()).startsWith("application/problem+json");
        assertThat(r.getResponse().getContentAsString()).contains("urn:problem-type:simpl:");
    }

    @Test
    void storeStoppedDuringApprovalAnswers503() throws Exception {
        IntegrationTest.WIREMOCK.resetAll();
        IntegrationTest.defaultStubs();
        ok(call(
                HttpMethod.POST,
                "/v1/onboardingProcedureTemplates",
                Tokens.manager(),
                Map.of(
                        "participantType",
                        Map.of("id", IntegrationTest.CONSUMER.toString()),
                        "description",
                        "Store test",
                        "identityAttributes",
                        List.of(),
                        "applicationInstructions",
                        "None",
                        "expirationTimeframe",
                        30,
                        "expirationTimeframeTimeUnit",
                        "DAY",
                        "documentTemplates",
                        List.of(Map.of(
                                "name",
                                "Statute",
                                "description",
                                "Statute",
                                "mandatory",
                                true,
                                "type",
                                "UPLOAD",
                                "mimeType",
                                Map.of("id", IntegrationTest.PDF_MIME.toString()))))));
        String app = Tokens.applicant("store-down");
        JsonNode created = ok(call(
                HttpMethod.POST,
                "/tier1/v2/onboardingRequests",
                app,
                Map.of(
                        "participantType", Map.of("id", IntegrationTest.CONSUMER.toString()),
                        "organization", "Store Org",
                        "contactEmail", "store@example.org")));
        String id = created.get("id").asString();
        String doc = created.get("documents").get(0).get("id").asString();
        ok(call(
                HttpMethod.PATCH,
                "/v1/onboardingRequests/" + id + "/documents",
                app,
                Map.of(
                        "id",
                        doc,
                        "filename",
                        "a.pdf",
                        "content",
                        java.util.Base64.getEncoder().encodeToString(IntegrationTest.PDF))));
        ok(call(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null));

        // the Identity Provider answers slowly: the store is stopped while the approval is in flight
        IntegrationTest.WIREMOCK.stubFor(post(urlPathEqualTo("/tier1/v2/participants"))
                .atPriority(1)
                .willReturn(aResponse()
                        .withStatus(201)
                        .withFixedDelay(4000)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"id\":\"0b0e5c1a-1111-4a4a-9b9b-000000000001\"}")));
        CompletableFuture<MvcResult> approve = CompletableFuture.supplyAsync(() -> {
            try {
                return call(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/approve", Tokens.notary(), null);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        Thread.sleep(1500);
        DB.stop();
        assertStoreDown(approve.get(60, TimeUnit.SECONDS));

        assertStoreDown(call(HttpMethod.GET, "/v1/onboardingRequests/" + id, Tokens.notary(), null));
        assertStoreDown(call(HttpMethod.GET, "/v1/onboardingRequests", Tokens.notary(), null));
        assertStoreDown(call(
                HttpMethod.POST,
                "/tier1/v2/onboardingRequests",
                Tokens.applicant("store-down-2"),
                Map.of(
                        "participantType", Map.of("id", IntegrationTest.CONSUMER.toString()),
                        "organization", "Other Org",
                        "contactEmail", "store2@example.org")));
        assertStoreDown(call(HttpMethod.GET, "/v1/onboardingProcedureTemplates", Tokens.manager(), null));
        MvcResult health =
                mvc.perform(request(HttpMethod.GET, "/actuator/health")).andReturn();
        assertThat(health.getResponse().getStatus()).isEqualTo(503);
    }
}
