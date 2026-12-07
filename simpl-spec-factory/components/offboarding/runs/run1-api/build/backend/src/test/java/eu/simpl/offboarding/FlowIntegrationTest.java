package eu.simpl.offboarding;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Integration test: real PostgreSQL in a container, neighbours in WireMock, Kafka mocked, tokens mocked. */
@SpringBootTest
@AutoConfigureMockMvc
class FlowIntegrationTest {
    static final PostgreSQLContainer PG = new PostgreSQLContainer("postgres:16-alpine")
            .withInitScript("init-test.sql");
    static final WireMockServer WM = new WireMockServer(WireMockConfiguration.options().dynamicPort());

    static {
        PG.start();
        WM.start();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", PG::getJdbcUrl);
        r.add("spring.datasource.username", PG::getUsername);
        r.add("spring.datasource.password", PG::getPassword);
        r.add("spring.flyway.user", PG::getUsername);
        r.add("spring.flyway.password", PG::getPassword);
        String base = "http://localhost:" + WM.port();
        r.add("offboarding.idp-base-url", () -> base + "/idp");
        r.add("offboarding.catalogue-base-url", () -> base + "/cat");
        r.add("offboarding.onboarding-base-url", () -> base + "/onb");
        r.add("offboarding.usersroles-base-url", () -> base + "/ur");
        r.add("offboarding.token-url", () -> base + "/token");
        r.add("offboarding.outbox-relay-interval", () -> "PT1S");
        r.add("offboarding.data-space-name", () -> "Example Health Data Space");
        r.add("offboarding.authority-name", () -> "Example Governance Authority");
        r.add("offboarding.authority-contact", () -> "support@ga.example");
    }

    @AfterAll
    static void stop() {
        WM.stop();
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    JdbcClient db;
    @MockitoBean
    KafkaTemplate<String, String> kafka;

    @BeforeEach
    void stubs() {
        WM.resetAll();
        WM.stubFor(com.github.tomakehurst.wiremock.client.WireMock.post("/token").willReturn(okJson("{\"access_token\":\"svc\",\"expires_in\":300}")));
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(CompletableFuture.completedFuture(null));
    }

    static RequestPostProcessor op(String sub) {
        return jwt().jwt(j -> j.subject(sub)).authorities(new SimpleGrantedAuthority("ROLE_IATTR_M"));
    }

    static String participant(UUID id, String status, String agents) {
        return "{\"id\":\"" + id + "\",\"organization\":\"ACME Corp\",\"tierOnePublicKey\":\"k\","
                + "\"applicantEmail\":\"legal@acme.example\",\"isAuthority\":false,"
                + "\"creationTimestamp\":\"2026-01-01T00:00:00Z\",\"updateTimestamp\":\"2026-01-01T00:00:00Z\","
                + "\"status\":\"" + status + "\",\"statusChangeTimestamp\":\"2026-01-01T00:00:00Z\","
                + "\"participantRoles\":[\"CONSUMER\"],\"agents\":" + agents + "}";
    }

    void stubParticipant(UUID id, String status, String unfilteredCreds) {
        WM.stubFor(get("/idp/participants/" + id).willReturn(okJson(participant(id, status, "[]"))));
        WM.stubFor(put("/idp/participants/" + id + "/status").willReturn(okJson(participant(id, "OFFBOARDED",
                "[]"))));
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/credentials"))
                .willReturn(okJson("{\"items\":" + unfilteredCreds + ",\"renew\":{}}")));
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/credentials"))
                .withQueryParam("status", equalTo("VALID")).willReturn(okJson("{\"items\":[],\"renew\":{}}")));
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/credentials"))
                .withQueryParam("status", equalTo("SUSPENDED")).willReturn(okJson("{\"items\":[],\"renew\":{}}")));
        String u = UUID.randomUUID().toString();
        WM.stubFor(get("/onb/participants/" + id + "/tier1Users").willReturn(okJson(
                "{\"participantId\":\"" + id + "\",\"userIds\":[\"" + u + "\"],\"recordedBy\":\"ONBOARDING\"}")));
        WM.stubFor(get("/ur/users/" + u).willReturn(okJson("{\"id\":\"" + u + "\",\"username\":\"a\","
                + "\"firstName\":\"A\",\"lastName\":\"B\",\"email\":\"a@acme.example\",\"roles\":[\"R1\",\"R2\"],"
                + "\"enabled\":true}")));
        WM.stubFor(put("/ur/users/" + u).willReturn(aResponse().withStatus(204)));
    }

    MockHttpServletRequestBuilder post(String path, String body) {
        return request(HttpMethod.POST, path).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    static final String REASON = "{\"reason\":\"Participant asked to leave, case GA-2026-114.\"}";

    @Test
    void completesAndRecordsAndSendsTheEmail() throws Exception {
        UUID id = UUID.randomUUID();
        stubParticipant(id, "ACTIVE", "[]");
        String loc = mvc.perform(post("/v1/participants/" + id + "/offboardings", REASON).with(op("op-1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.result").value("COMPLETED"))
                .andExpect(jsonPath("$.participant.status").value("OFFBOARDED"))
                .andExpect(jsonPath("$.checks[0].outcome").value("NOT_APPLICABLE"))
                .andExpect(jsonPath("$.disabledAccounts").value(1))
                .andExpect(jsonPath("$.notification").value("QUEUED"))
                .andExpect(jsonPath("$.requestedBy").value("op-1"))
                .andReturn().getResponse().getHeader("Location");
        WM.verify(putRequestedFor(urlPathEqualTo("/idp/participants/" + id + "/status"))
                .withRequestBody(matchingJsonPath("$.status", equalTo("OFFBOARDING"))));
        WM.verify(putRequestedFor(urlPathEqualTo("/idp/participants/" + id + "/status"))
                .withRequestBody(matchingJsonPath("$.status", equalTo("OFFBOARDED"))));
        Thread.sleep(8000);
        mvc.perform(request(HttpMethod.GET, loc).with(op("op-2"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("COMPLETED")).andExpect(jsonPath("$.notification").value("SENT"));
        assertThat(db.sql("SELECT count(*) FROM email_outbox WHERE recipient IS NOT NULL AND participant_id = ?")
                .param(id).query(Long.class).single()).isZero();
        // OFFBOARDED now: a repeat is refused
        WM.stubFor(get("/idp/participants/" + id).willReturn(okJson(participant(id, "OFFBOARDED", "[]"))));
        mvc.perform(post("/v1/participants/" + id + "/offboardings", REASON).with(op("op-1")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:offboarding:invalidState"));
    }

    @Test
    void stoppedThenForcedWithFourEyes() throws Exception {
        UUID id = UUID.randomUUID();
        stubParticipant(id, "ACTIVE", "[{\"credentialId\":\"c1\",\"status\":\"EXPIRED\"}]");
        mvc.perform(post("/v1/participants/" + id + "/forcedOffboardingRequests", REASON).with(op("op-1")))
                .andExpect(status().isConflict());
        mvc.perform(post("/v1/participants/" + id + "/offboardings", REASON).with(op("op-1")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.result").value("STOPPED"))
                .andExpect(jsonPath("$.checks[0].outcome").value("NOT_POSSIBLE"))
                .andExpect(jsonPath("$.notification").value("NOT_APPLICABLE"));
        String rid = com.jayway.jsonpath.JsonPath.read(mvc.perform(post("/v1/participants/" + id
                        + "/forcedOffboardingRequests", REASON).with(op("op-1")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.state").value("PENDING"))
                .andReturn().getResponse().getContentAsString(), "$.id");
        mvc.perform(post("/v1/participants/" + id + "/forcedOffboardingRequests", REASON).with(op("op-3")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:offboarding:resourceInUse"));
        mvc.perform(request(HttpMethod.GET, "/v1/participants/" + id + "/forcedOffboardingRequests?states=PENDING")
                .with(op("op-2"))).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(rid));
        String confirm = "/v1/participants/" + id + "/forcedOffboardingRequests/" + rid + "/confirmation";
        mvc.perform(request(HttpMethod.POST, confirm).with(op("op-1"))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:offboarding:sameOperator"));
        mvc.perform(request(HttpMethod.POST, confirm).with(op("op-2"))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.result").value("FORCED"))
                .andExpect(jsonPath("$.forcedRequest.requestedBy").value("op-1"))
                .andExpect(jsonPath("$.forcedRequest.confirmedBy").value("op-2"))
                .andExpect(header().exists("Location"));
        mvc.perform(request(HttpMethod.POST, confirm).with(op("op-3"))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:offboarding:invalidState"));
        mvc.perform(request(HttpMethod.POST, "/v1/participants/" + id + "/forcedOffboardingRequests/" + rid
                + "/cancellation").with(op("op-3"))).andExpect(status().isConflict());
    }

    @Test
    void failedRevocationInterruptsAndRepeatCompletes() throws Exception {
        UUID id = UUID.randomUUID();
        stubParticipant(id, "ACTIVE", "[]");
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/credentials"))
                .withQueryParam("status", equalTo("VALID"))
                .willReturn(okJson("{\"items\":[{\"credentialId\":\"v1\"},{\"credentialId\":\"v2\"}],\"renew\":{}}")));
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + id + "/credentials"))
                .willReturn(okJson("{\"items\":[],\"renew\":{}}")).atPriority(9));
        WM.stubFor(patch(urlPathEqualTo("/idp/credentials/v1")).willReturn(okJson("{}")));
        WM.stubFor(patch(urlPathEqualTo("/idp/credentials/v2")).willReturn(aResponse().withStatus(503)));
        mvc.perform(post("/v1/participants/" + id + "/offboardings", REASON).with(op("op-1")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.result").value("INTERRUPTED"))
                .andExpect(jsonPath("$.participant.status").value("OFFBOARDING"))
                .andExpect(jsonPath("$.failedRevocations").value(1));
        WM.stubFor(get("/idp/participants/" + id).willReturn(okJson(participant(id, "OFFBOARDING", "[]"))));
        WM.stubFor(patch(urlPathEqualTo("/idp/credentials/v2")).willReturn(okJson("{}")));
        mvc.perform(post("/v1/participants/" + id + "/offboardings", REASON).with(op("op-2")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.result").value("COMPLETED"))
                .andExpect(jsonPath("$.checks.length()").value(0));
        assertThat(db.sql("SELECT count(*) FROM offboarding_entry WHERE participant_id = ? AND kind = 'END'")
                .param(id).query(Long.class).single()).isEqualTo(2);
    }

    @Test
    void refusalsInTheD5Order() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(post("/v1/participants/" + id + "/offboardings", REASON)).andExpect(status().isUnauthorized());
        mvc.perform(post("/v1/participants/not-a-uuid/offboardings", REASON).with(jwt()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/v1/participants/not-a-uuid/offboardings", REASON).with(op("a")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/v1/participants/" + id + "/offboardings", "{\"reason\":\"                         \"}")
                .with(op("a"))).andExpect(status().isBadRequest());
        mvc.perform(post("/v1/participants/" + id + "/offboardings", "{\"reason\":\"x\",\"reason\":\"y\"}")
                .with(op("a"))).andExpect(status().isBadRequest());
        mvc.perform(request(HttpMethod.POST, "/v1/participants/" + id + "/offboardings")
                .contentType(MediaType.TEXT_PLAIN).content("x").with(op("a")))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(post("/v1/participants/" + id + "/offboardings", REASON).accept(MediaType.TEXT_HTML)
                .with(op("a"))).andExpect(status().isNotAcceptable());
        mvc.perform(post("/v1/participants/" + id + "/offboardings", "{\"reason\":\"" + "a".repeat(17000) + "\"}")
                .with(op("a"))).andExpect(status().isPayloadTooLarge());
        WM.stubFor(get("/idp/participants/" + id).willReturn(aResponse().withStatus(404)));
        mvc.perform(post("/v1/participants/" + id + "/offboardings", REASON).with(op("a")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.instance").value(org.hamcrest.Matchers.startsWith("urn:uuid:")));
        WM.stubFor(get("/idp/participants/" + id).willReturn(aResponse().withStatus(500)));
        mvc.perform(post("/v1/participants/" + id + "/offboardings", REASON).with(op("a")))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(request(HttpMethod.DELETE, "/v1/participants/" + id + "/offboardings").with(op("a")))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(request(HttpMethod.GET, "/v1/participants/" + id + "/forcedOffboardingRequests?states=X")
                .with(op("a"))).andExpect(status().isBadRequest());
    }
}
