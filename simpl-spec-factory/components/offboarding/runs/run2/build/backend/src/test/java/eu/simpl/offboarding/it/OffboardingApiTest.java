package eu.simpl.offboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.tomakehurst.wiremock.WireMockServer;
import eu.simpl.offboarding.service.Jobs;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Service-level tests with a real Postgres (Testcontainers) and WireMock neighbours (A35: the inside criteria). */
@SpringBootTest
@AutoConfigureMockMvc
class OffboardingApiTest {

    static final PostgreSQLContainer PG = new PostgreSQLContainer(org.testcontainers.utility.DockerImageName.parse(
            "postgres:16-alpine@sha256:f2f98726820d0342055351c6e9d36e705f5bfffb3dd53ff556325114b08afb6d")
            .asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("offboarding").withUsername("offboarding").withPassword("owner-pw");
    static final WireMockServer WM = new WireMockServer(options().dynamicPort());
    static final JsonMapper JSON = JsonMapper.builder().build();
    static final String REASON = "{\"reason\":\"The participant asked to leave the data space\"}";

    static {
        PG.start();
        WM.start();
    }

    @AfterAll
    static void stop() {
        WM.stop();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        String base = "http://localhost:" + WM.port();
        r.add("spring.datasource.url", PG::getJdbcUrl);
        r.add("spring.flyway.url", PG::getJdbcUrl);
        r.add("spring.datasource.password", () -> "app-pw");
        r.add("spring.flyway.password", () -> "owner-pw");
        r.add("spring.flyway.placeholders.appPassword", () -> "app-pw");
        r.add("offboarding.idp-base-url", () -> base + "/idp/tier1/v2");
        r.add("offboarding.catalogue-base-url", () -> base + "/catalogue/v1");
        r.add("offboarding.onboarding-base-url", () -> base + "/onboarding/v1");
        r.add("offboarding.usersroles-base-url", () -> base + "/usersroles");
        r.add("offboarding.token-url", () -> base + "/token");
        r.add("offboarding.client-secret", () -> "secret");
        r.add("offboarding.data-space-name", () -> "Test Space");
        r.add("offboarding.authority-name", () -> "Test Authority");
        r.add("offboarding.authority-contact", () -> "ga@ga.example");
        r.add("offboarding.kafka-bootstrap", () -> "localhost:1");
        r.add("offboarding.retry-waits", () -> "PT0.01S,PT0.01S");
        r.add("offboarding.jobs.expiry-interval", () -> "PT1H");
        r.add("offboarding.jobs.recovery-interval", () -> "PT1H");
        r.add("offboarding.jobs.outbox-interval", () -> "PT1H");
        r.add("spring.ssl.bundle.pem.agents.keystore.certificate", () -> "classpath:pki/client.crt");
        r.add("spring.ssl.bundle.pem.agents.keystore.private-key", () -> "classpath:pki/client.pk8");
        r.add("spring.ssl.bundle.pem.agents.truststore.certificate", () -> "classpath:pki/client.crt");
        r.add("management.server.port", () -> "0");
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    Jobs jobs;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    eu.simpl.offboarding.client.AgentClient agents;

    static JwtRequestPostProcessor operator(String sub) {
        return jwt().jwt(j -> j.subject(sub)).authorities(new SimpleGrantedAuthority("IATTR_M"));
    }

    static void participant(UUID id, String status, List<Map<String, Object>> agents, List<String> roles,
                            String email) {
        Map<String, Object> body = new java.util.LinkedHashMap<>(Map.of("id", id.toString(),
                "organization", "Org " + id.toString().substring(0, 8), "tierOnePublicKey", "k",
                "creationTimestamp", "2026-01-01T00:00:00Z", "updateTimestamp", "2026-01-01T00:00:00Z",
                "status", status, "statusChangeTimestamp", "2026-01-01T00:00:00Z", "participantRoles", roles,
                "agents", agents, "isAuthority", false));
        if (email != null) {
            body.put("applicantEmail", email);
        }
        WM.stubFor(get(urlPathEqualTo("/idp/tier1/v2/participants/" + id)).willReturn(okJson(JSON.writeValueAsString(body))));
    }

    static {
        WM.stubFor(post(urlPathEqualTo("/token")).willReturn(okJson("{\"access_token\":\"t\",\"expires_in\":300}")));
        WM.stubFor(get(urlPathMatching("/idp/tier1/v2/participants/[^/]+/credentials"))
                .willReturn(okJson("{\"page\":0,\"pageSize\":100,\"total\":0,\"items\":[]}")));
        WM.stubFor(put(urlPathMatching("/idp/tier1/v2/participants/[^/]+/status")).willReturn(okJson("{}")));
        WM.stubFor(get(urlPathMatching("/onboarding/v1/participants/[^/]+/tier1Users")).willReturn(okJson(
                "{\"participantId\":\"x\",\"userIds\":[\"11111111-1111-4111-8111-111111111111\","
                        + "\"22222222-2222-4222-8222-222222222222\"],\"recordedBy\":\"ONBOARDING\"}")));
        WM.stubFor(get(urlEqualTo("/usersroles/users/11111111-1111-4111-8111-111111111111")).willReturn(okJson(
                "{\"id\":\"11111111-1111-4111-8111-111111111111\",\"username\":\"u\",\"firstName\":\"F\","
                        + "\"lastName\":\"L\",\"email\":\"u@p.example\",\"enabled\":true}")));
        WM.stubFor(get(urlEqualTo("/usersroles/users/22222222-2222-4222-8222-222222222222"))
                .willReturn(aResponse().withStatus(404)));
        WM.stubFor(put(urlPathMatching("/usersroles/users/.*")).willReturn(aResponse().withStatus(204)));
        WM.stubFor(any(urlPathMatching("/idp/tier1/v2/participants/[^/]+")).atPriority(10)
                .willReturn(aResponse().withStatus(404)));
    }

    ResultActions offboard(UUID id, String sub) throws Exception {
        return mvc.perform(request(HttpMethod.POST, "/v1/participants/" + id + "/offboardings").with(operator(sub))
                .contentType(MediaType.APPLICATION_JSON).content(REASON));
    }

    JsonNode body(ResultActions r) throws Exception {
        return JSON.readTree(r.andReturn().getResponse().getContentAsString());
    }

    @Test
    void completedAttemptDisablesAccountsAndQueuesMail() throws Exception {
        UUID id = UUID.randomUUID();
        participant(id, "ACTIVE", List.of(), List.of("CONSUMER"), "contact@p.example");
        JsonNode a = body(offboard(id, "op-1").andExpect(status().isCreated())
                .andExpect(header().exists("Location")));
        assertThat(a.path("result").asString()).isEqualTo("COMPLETED");
        assertThat(a.path("disabledAccounts").asInt()).isEqualTo(1);
        assertThat(a.path("failedAccounts").asInt()).isZero();
        assertThat(a.path("notification").asString()).isEqualTo("QUEUED");
        WM.verify(putRequestedFor(urlEqualTo("/usersroles/users/11111111-1111-4111-8111-111111111111"))
                .withHeader("X-Simpl-Operator-Id", equalTo("op-1"))
                .withRequestBody(matchingJsonPath("$.enabled", equalTo("false"))));
        WM.verify(putRequestedFor(urlEqualTo("/idp/tier1/v2/participants/" + id + "/status"))
                .withRequestBody(matchingJsonPath("$.status", equalTo("OFFBOARDED"))));

        String oid = a.path("id").asString();
        mvc.perform(request(HttpMethod.GET, "/v1/participants/" + id + "/offboardings/" + oid).with(operator("op-2")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.result").value("COMPLETED"));
        UUID other = UUID.randomUUID();
        participant(other, "ACTIVE", List.of(), List.of("CONSUMER"), null);
        mvc.perform(request(HttpMethod.GET, "/v1/participants/" + other + "/offboardings/" + oid).with(operator("op-2")))
                .andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select state from email_outbox where attempt_id = ?::uuid", String.class, oid))
                .isIn("QUEUED", "SENT");
    }

    @Test
    void participantWithoutAddressGetsNoAddress() throws Exception {
        UUID id = UUID.randomUUID();
        participant(id, "ACTIVE", List.of(), List.of("CONSUMER"), null);
        offboard(id, "op-1").andExpect(status().isCreated()).andExpect(jsonPath("$.notification").value("NO_ADDRESS"));
    }

    @Test
    void offboardedParticipantIsInvalidState() throws Exception {
        UUID id = UUID.randomUUID();
        participant(id, "OFFBOARDED", List.of(), List.of("CONSUMER"), null);
        offboard(id, "op-1").andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:offboarding:invalidState"));
    }

    @Test
    void stoppedThenForcedWithFourEyes() throws Exception {
        UUID id = UUID.randomUUID();
        participant(id, "ACTIVE", List.of(Map.of("tier2Fqdn", "agent.not-allowed.invalid", "credentialId", "zQm1",
                "credentialStatus", "VALID", "registrationTimestamp", "2026-01-01T00:00:00Z")), List.of("CONSUMER"),
                "c@p.example");
        offboard(id, "op-1").andExpect(status().isCreated()).andExpect(jsonPath("$.result").value("STOPPED"))
                .andExpect(jsonPath("$.checks[0].outcome").value("NOT_POSSIBLE"));
        String base = "/v1/participants/" + id + "/forcedOffboardingRequests";
        JsonNode req = body(mvc.perform(request(HttpMethod.POST, base).with(operator("op-1"))
                .contentType(MediaType.APPLICATION_JSON).content(REASON)).andExpect(status().isCreated()));
        assertThat(req.path("state").asString()).isEqualTo("PENDING");
        assertThat(req.has("expiresAt")).isTrue();
        mvc.perform(request(HttpMethod.POST, base).with(operator("op-3")).contentType(MediaType.APPLICATION_JSON)
                .content(REASON)).andExpect(status().isConflict());
        mvc.perform(request(HttpMethod.GET, base).with(operator("op-2"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].state").value("PENDING"));
        String confirm = base + "/" + req.path("id").asString() + "/confirmation";
        mvc.perform(request(HttpMethod.POST, confirm).with(operator("op-1")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:offboarding:sameOperator"));
        JsonNode forced = body(mvc.perform(request(HttpMethod.POST, confirm).with(operator("op-2")))
                .andExpect(status().isCreated()));
        assertThat(forced.path("result").asString()).isEqualTo("FORCED");
        assertThat(forced.path("forcedRequest").path("confirmedBy").asString()).isEqualTo("op-2");
        mvc.perform(request(HttpMethod.POST, confirm).with(operator("op-3")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:offboarding:invalidState"));
    }

    @Test
    void cancelledRequestCannotBeCancelledTwice() throws Exception {
        UUID id = UUID.randomUUID();
        participant(id, "ACTIVE", List.of(Map.of("tier2Fqdn", "127.0.0.1", "credentialId", "zQm1",
                "credentialStatus", "VALID", "registrationTimestamp", "2026-01-01T00:00:00Z")), List.of(), null);
        WM.stubFor(get(urlPathEqualTo("/catalogue/v1/participants/" + id + "/activeResourceDescriptionSummary"))
                .willReturn(okJson("{\"participantId\":\"" + id + "\",\"active\":0,\"countedAt\":\"2026-12-01T00:00:00Z\"}")));
        offboard(id, "op-1").andExpect(status().isCreated()).andExpect(jsonPath("$.result").value("STOPPED"));
        String base = "/v1/participants/" + id + "/forcedOffboardingRequests";
        JsonNode req = body(mvc.perform(request(HttpMethod.POST, base).with(operator("op-1"))
                .contentType(MediaType.APPLICATION_JSON).content(REASON)).andExpect(status().isCreated()));
        String cancel = base + "/" + req.path("id").asString() + "/cancellation";
        mvc.perform(request(HttpMethod.POST, cancel).with(operator("op-2"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("CANCELLED"));
        mvc.perform(request(HttpMethod.POST, cancel).with(operator("op-2"))).andExpect(status().isConflict());
        mvc.perform(request(HttpMethod.POST, base + "/" + UUID.randomUUID() + "/cancellation").with(operator("op-2")))
                .andExpect(status().isNotFound());
    }

    @Test
    void refusalsFollowTheOrderOfD5() throws Exception {
        UUID id = UUID.randomUUID();
        String path = "/v1/participants/" + id + "/offboardings";
        mvc.perform(request(HttpMethod.POST, path).contentType(MediaType.APPLICATION_JSON).content(REASON))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:offboarding:authenticationRequired"));
        mvc.perform(request(HttpMethod.POST, path).with(jwt()).contentType(MediaType.APPLICATION_JSON).content(REASON))
                .andExpect(status().isForbidden());
        mvc.perform(delete(path)).andExpect(status().isMethodNotAllowed()).andExpect(header().string("Allow", "POST"));
        mvc.perform(request(HttpMethod.POST, path).with(operator("op-1")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"" + "x".repeat(20000) + "\"}")).andExpect(status().isPayloadTooLarge());
        mvc.perform(request(HttpMethod.POST, path).with(operator("op-1")).contentType(MediaType.TEXT_PLAIN)
                .content(REASON)).andExpect(status().isUnsupportedMediaType());
        mvc.perform(request(HttpMethod.POST, path).with(operator("op-1")).contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_HTML).content(REASON)).andExpect(status().isNotAcceptable());
        mvc.perform(request(HttpMethod.POST, path).with(operator("op-1")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"too short\"}")).andExpect(status().isBadRequest());
        mvc.perform(request(HttpMethod.POST, path).with(operator("op-1")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"" + " ".repeat(30) + "\"}")).andExpect(status().isBadRequest());
        mvc.perform(request(HttpMethod.POST, path).with(operator("op-1")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"long enough reason text here\",\"x\":1}")).andExpect(status().isBadRequest());
        mvc.perform(request(HttpMethod.POST, "/v1/participants/not-a-uuid/offboardings").with(operator("op-1"))
                .contentType(MediaType.APPLICATION_JSON).content(REASON)).andExpect(status().isBadRequest());
        offboard(id, "op-1").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:offboarding:resourceNotFound"));
        mvc.perform(request(HttpMethod.GET, "/v1/participants/" + id + "/forcedOffboardingRequests")
                .with(operator("op-1"))).andExpect(status().isNotFound());
        mvc.perform(request(HttpMethod.GET, "/v1/openapi.yaml")).andExpect(status().isOk());
        mvc.perform(request(HttpMethod.GET, "/v1/nothing-here").with(operator("op-1")))
                .andExpect(status().isNotFound());
        mvc.perform(request(HttpMethod.GET, "/v1/participants/" + id + "/offboardings/nope").with(operator("op-1")))
                .andExpect(status().isBadRequest());
        mvc.perform(request(HttpMethod.GET, "/error")).andExpect(status().is4xxClientError());
        UUID down = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/idp/tier1/v2/participants/" + down)).willReturn(aResponse().withStatus(503)));
        offboard(down, "op-1").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:offboarding:dependencyUnavailable"));
    }

    /** A participant whose contract check is NOT_POSSIBLE, offboarded through a confirmed forced request. */
    JsonNode forcedAttempt(UUID id) throws Exception {
        offboard(id, "op-1").andExpect(status().isCreated()).andExpect(jsonPath("$.result").value("STOPPED"));
        String base = "/v1/participants/" + id + "/forcedOffboardingRequests";
        JsonNode req = body(mvc.perform(request(HttpMethod.POST, base).with(operator("op-1"))
                .contentType(MediaType.APPLICATION_JSON).content(REASON)).andExpect(status().isCreated()));
        return body(mvc.perform(request(HttpMethod.POST, base + "/" + req.path("id").asString() + "/confirmation")
                .with(operator("op-2"))).andExpect(status().isCreated()));
    }

    static List<Map<String, Object>> unreachableAgent() {
        return List.of(Map.of("tier2Fqdn", "agent.not-allowed.invalid", "credentialId", "zQm1",
                "credentialStatus", "VALID", "registrationTimestamp", "2026-01-01T00:00:00Z"));
    }

    static void credentials(UUID id, String status, String items) {
        WM.stubFor(get(urlPathEqualTo("/idp/tier1/v2/participants/" + id + "/credentials")).atPriority(1)
                .withQueryParam("status", equalTo(status))
                .willReturn(okJson("{\"page\":0,\"pageSize\":100,\"total\":1,\"items\":" + items + "}")));
    }

    @Test
    void failedRevocationInterruptsAndSkipsAccounts() throws Exception {
        UUID id = UUID.randomUUID();
        participant(id, "ACTIVE", unreachableAgent(), List.of("CONSUMER"), "c@p.example");
        credentials(id, "VALID", "[{\"credentialId\":\"zOk" + id.toString().substring(0, 8)
                + "\",\"status\":\"VALID\"},{\"credentialId\":\"zBad" + id.toString().substring(0, 8)
                + "\",\"status\":\"VALID\"}]");
        credentials(id, "SUSPENDED", "[{\"credentialId\":\"zGone" + id.toString().substring(0, 8)
                + "\",\"status\":\"SUSPENDED\"}]");
        WM.stubFor(get(urlPathEqualTo("/idp/tier1/v2/credentials/zGone" + id.toString().substring(0, 8)))
                .willReturn(okJson("{\"status\":\"REVOKED\"}")));
        WM.stubFor(any(urlPathMatching("/idp/tier1/v2/credentials/zOk.*")).willReturn(okJson("{}")));
        WM.stubFor(com.github.tomakehurst.wiremock.client.WireMock.patch(
                urlPathMatching("/idp/tier1/v2/credentials/zBad.*")).willReturn(aResponse().withStatus(500)));
        JsonNode a = forcedAttempt(id);
        assertThat(a.path("result").asString()).isEqualTo("INTERRUPTED");
        assertThat(a.path("revokedCredentials").asInt()).isEqualTo(1);
        assertThat(a.path("failedRevocations").asInt()).isEqualTo(1);
        assertThat(a.path("disabledAccounts").asInt()).isZero();
    }

    @Test
    void failedAccountInterrupts() throws Exception {
        UUID id = UUID.randomUUID();
        participant(id, "ACTIVE", unreachableAgent(), List.of("CONSUMER"), "c@p.example");
        WM.stubFor(get(urlPathEqualTo("/onboarding/v1/participants/" + id + "/tier1Users")).atPriority(1)
                .willReturn(okJson("{\"participantId\":\"" + id + "\",\"userIds\":[\"not-a-uuid\","
                        + "\"33333333-3333-4333-8333-333333333333\"],\"recordedBy\":\"BACKFILL\"}")));
        WM.stubFor(get(urlEqualTo("/usersroles/users/33333333-3333-4333-8333-333333333333")).willReturn(okJson(
                "{\"id\":\"33333333-3333-4333-8333-333333333333\",\"username\":\"u\",\"enabled\":false}")));
        JsonNode a = forcedAttempt(id);
        assertThat(a.path("result").asString()).isEqualTo("INTERRUPTED");
        assertThat(a.path("failedAccounts").asInt()).isEqualTo(1);

        UUID second = UUID.randomUUID();
        participant(second, "ACTIVE", unreachableAgent(), List.of("CONSUMER"), null);
        WM.stubFor(get(urlPathEqualTo("/onboarding/v1/participants/" + second + "/tier1Users")).atPriority(1)
                .willReturn(aResponse().withStatus(500)));
        assertThat(forcedAttempt(second).path("result").asString()).isEqualTo("INTERRUPTED");
    }

    @Test
    void agentAddressesAreCheckedBeforeAnyCall() {
        java.time.Instant deadline = java.time.Instant.now().plusSeconds(5);
        for (String host : List.of("localhost", "127.0.0.1", "agent.other-suffix.org", "no-such-host.example",
                "-bad-.example")) {
            assertThat(agents.ask(host, java.util.Set.of("zQm1"), deadline).possible()).as(host).isFalse();
        }
        assertThat(agents.circuitOpen("never-called.example")).isFalse();
    }

    @Test
    void attemptEntriesAreInsertOnly() throws Exception {
        try (Connection c = DriverManager.getConnection(PG.getJdbcUrl(), "offboarding_app", "app-pw")) {
            assertThatThrownBy(() -> c.createStatement().executeUpdate("update attempt_start set reason = 'x'"))
                    .hasMessageContaining("permission denied");
            assertThatThrownBy(() -> c.createStatement().executeUpdate("delete from attempt_end"))
                    .hasMessageContaining("permission denied");
        }
    }

    @Test
    void recoveryClosesAnOpenAttemptFromTheStatus() throws Exception {
        UUID id = UUID.randomUUID();
        UUID attempt = UUID.randomUUID();
        participant(id, "OFFBOARDED", List.of(), List.of("CONSUMER"), "c@p.example");
        try (Connection c = DriverManager.getConnection(PG.getJdbcUrl(), "offboarding", "owner-pw")) {
            var st = c.prepareStatement("insert into attempt_start (id, participant_id, requested_by, requested_at,"
                    + " reason, checks, proceeds) values (?, ?, 'op-1', now() - interval '10 minutes',"
                    + " 'A reason long enough for the record', '[]'::jsonb, true)");
            st.setObject(1, attempt);
            st.setObject(2, id);
            st.executeUpdate();
        }
        jobs.recover();
        Map<String, Object> end = jdbc.queryForMap("select result, recovered from attempt_end where attempt_id = ?",
                attempt);
        assertThat(end).containsEntry("result", "COMPLETED").containsEntry("recovered", true);
        jobs.expire();
    }
}
