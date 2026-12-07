package eu.simpl.offboarding;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import eu.simpl.offboarding.client.SimplHttpClientAdapter;
import eu.simpl.offboarding.config.AppClock;
import eu.simpl.offboarding.domain.Model.ForcedSummary;
import eu.simpl.offboarding.jobs.Jobs;
import eu.simpl.offboarding.jobs.MailPublisher;
import eu.simpl.offboarding.store.Store;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class IntegrationTest {
    @Container
    static final PostgreSQLContainer DB = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("offboarding").withUsername("offboarding").withPassword("pw");
    static final WireMockServer WM = new WireMockServer(0);
    static final int MGMT = freePort();
    static final String IDP = "/idp/tier1/v2";

    static {
        WM.start();
    }

    @LocalServerPort
    int port;
    @Autowired
    JsonMapper mapper;
    @Autowired
    Jobs jobs;
    @Autowired
    Store store;
    @Autowired
    AppClock clock;
    @MockitoBean
    SimplHttpClientAdapter agents;
    @MockitoBean
    MailPublisher publisher;
    final HttpClient http = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("offboarding.idp-base-url", () -> WM.baseUrl() + IDP);
        r.add("offboarding.catalogue-base-url", () -> WM.baseUrl() + "/catalogue/v1");
        r.add("offboarding.onboarding-base-url", () -> WM.baseUrl() + "/onboarding/v1");
        r.add("offboarding.usersroles-base-url", () -> WM.baseUrl() + "/usersroles");
        r.add("offboarding.token-uri", () -> WM.baseUrl() + "/token");
        r.add("offboarding.management-port", () -> MGMT);
        r.add("offboarding.data-space-name", () -> "Example Health Data Space");
        r.add("offboarding.authority-name", () -> "Example Governance Authority");
        r.add("offboarding.authority-contact", () -> "support@ga.example");
        r.add("offboarding.test-clock", () -> "true");
        r.add("offboarding.lock-ttl", () -> "PT2S");
        r.add("offboarding.retry-waits", () -> "PT0.05S,PT0.1S");
        r.add("offboarding.expiry-job-interval", () -> "PT1H");
        r.add("offboarding.recovery-job-interval", () -> "PT1H");
        r.add("offboarding.outbox-relay-interval", () -> "PT1H");
        r.add("spring.datasource.url", DB::getJdbcUrl);
        r.add("spring.datasource.username", DB::getUsername);
        r.add("spring.datasource.password", DB::getPassword);
        r.add("spring.flyway.url", DB::getJdbcUrl);
        r.add("spring.flyway.user", DB::getUsername);
        r.add("spring.flyway.password", DB::getPassword);
    }

    @TestConfiguration
    static class Tokens {
        @Bean
        @Primary
        JwtDecoder testDecoder() {
            return token -> {
                Map<String, String> users = Map.of("op1", "IATTR_M", "op2", "IATTR_M", "notary", "NOTARY");
                if (!users.containsKey(token)) {
                    throw new BadJwtException("invalid");
                }
                return Jwt.withTokenValue(token).header("alg", "none").subject("user-" + token)
                        .claim("realm_access", Map.of("roles", List.of(users.get(token))))
                        .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
            };
        }
    }

    @AfterAll
    static void stop() {
        WM.stop();
    }

    @BeforeEach
    void reset() {
        WM.resetAll();
        WM.stubFor(post("/token").willReturn(okJson("{\"access_token\":\"svc\",\"token_type\":\"Bearer\"}")));
        WM.stubFor(patch(urlPathMatching(IDP + "/credentials/.*")).willReturn(okJson("{}")));
        WM.stubFor(put(urlPathMatching(IDP + "/participants/.*/status")).willReturn(okJson("{}")));
        WM.stubFor(get(urlPathMatching(IDP + "/credentials/.*")).willReturn(okJson("{\"status\":\"SUSPENDED\"}")));
        WM.stubFor(get(urlPathMatching("/catalogue/v1/participants/.*/activeResourceDescriptionSummary"))
                .willReturn(okJson("{\"active\":0,\"countedAt\":\"2026-12-04T10:00:00Z\"}")));
        when(publisher.publish(any())).thenReturn(true);
        clock.reset();
    }

    // ---- helpers ----

    static int freePort() {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    record Res(int status, JsonNode body, HttpResponse<String> raw) {
        String type() {
            String t = body.path("type").asString("");
            return t.substring(t.lastIndexOf(':') + 1);
        }
    }

    Res call(String method, String path, String token, String body, String contentType, String accept) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        if (contentType != null) {
            b.header("Content-Type", contentType);
        }
        if (accept != null) {
            b.header("Accept", accept);
        }
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        JsonNode node = r.body() == null || r.body().isBlank() || !r.body().trim().startsWith("{") ? mapper.createObjectNode()
                : mapper.readTree(r.body());
        return new Res(r.statusCode(), node, r);
    }

    Res offboard(String pid, String token) throws Exception {
        return call("POST", "/v1/participants/" + pid + "/offboardings", token,
                "{\"reason\":\"Participant asked to leave, case GA-2026-114.\"}", "application/json", null);
    }

    Res forced(String pid, String token) throws Exception {
        return call("POST", "/v1/participants/" + pid + "/forcedOffboardingRequests", token,
                "{\"reason\":\"The agent is gone, contracts ended by letter.\"}", "application/json", null);
    }

    static void participant(String pid, String status, boolean authority, String roles, String agents) {
        stub(get(IDP + "/participants/" + pid), 200, "{\"id\":\"" + pid + "\",\"organization\":\"ACME Corp\","
                + "\"applicantEmail\":\"legal@acme.example\",\"isAuthority\":" + authority + ",\"status\":\"" + status
                + "\",\"participantRoles\":[" + roles + "],\"agents\":[" + agents + "]}");
    }

    static String agent(String host, String status) {
        return "{\"tier2Fqdn\":\"" + host + "\",\"credentialId\":\"z" + host + "\",\"credentialStatus\":\"" + status + "\"}";
    }

    static void creds(String pid, String status, String... ids) {
        StringBuilder items = new StringBuilder();
        for (String id : ids) {
            items.append(items.isEmpty() ? "" : ",").append("{\"credentialId\":\"").append(id).append("\"}");
        }
        WM.stubFor(get(urlPathEqualTo(IDP + "/participants/" + pid + "/credentials"))
                .withQueryParam("status", equalTo(status)).willReturn(okJson("{\"items\":[" + items + "]}")));
    }

    static void users(String pid, String... ids) {
        StringBuilder list = new StringBuilder();
        for (String id : ids) {
            list.append(list.isEmpty() ? "" : ",").append('"').append(id).append('"');
        }
        stub(get("/onboarding/v1/participants/" + pid + "/tier1Users"), 200,
                "{\"participantId\":\"" + pid + "\",\"userIds\":[" + list + "],\"recordedBy\":\"ONBOARDING\"}");
    }

    static void stub(MappingBuilder m, int status, String body) {
        WM.stubFor(m.willReturn(aResponse().withStatus(status).withHeader("Content-Type", "application/json")
                .withBody(body)));
    }

    static String pid() {
        return UUID.randomUUID().toString();
    }

    static List<LoggedRequest> journal(String method, String pathPart) {
        return WM.findAll(com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor(anyUrl())).stream()
                .filter(r -> r.getMethod().getName().equals(method) && r.getUrl().contains(pathPart)).toList();
    }

    void consumerWithAgent(String pid, Integer count) {
        participant(pid, "ACTIVE", false, "\"CONSUMER\"", agent("a-" + pid.substring(0, 8) + ".example", "VALID"));
        when(agents.activeContracts(eq("a-" + pid.substring(0, 8) + ".example"), anySet(), any())).thenReturn(count);
    }

    // ---- scenarios ----

    @Test
    void completedOffboardingRunsEveryStepInOrder() throws Exception {
        String pid = pid();
        participant(pid, "ACTIVE", false, "\"PROVIDER\",\"CONSUMER\"", agent("a-" + pid.substring(0, 8) + ".example", "VALID"));
        when(agents.activeContracts(any(), anySet(), any())).thenReturn(0);
        creds(pid, "VALID", "c1", "c2");
        creds(pid, "SUSPENDED", "c3");
        users(pid, "u1", "u2", "u3");
        stub(get("/usersroles/users/u1"), 200, "{\"id\":\"u1\",\"username\":\"a\",\"enabled\":true,\"roles\":[\"R1\"]}");
        stub(get("/usersroles/users/u2"), 200, "{\"id\":\"u2\",\"username\":\"b\",\"enabled\":false}");
        stub(get("/usersroles/users/u3"), 404, "{}");
        stub(put("/usersroles/users/u1"), 204, "");
        Res r = offboard(pid, "op1");
        assertEquals(201, r.status(), r.raw().body());
        assertEquals("COMPLETED", r.body().path("result").asString());
        assertEquals("OFFBOARDED", r.body().path("participant").path("status").asString());
        assertEquals(3, r.body().path("revokedCredentials").asInt());
        assertEquals(1, r.body().path("disabledAccounts").asInt());
        assertEquals("u1", r.body().path("disabledUserIds").get(0).asString());
        assertEquals("QUEUED", r.body().path("notification").asString());
        assertEquals(2, r.body().path("checks").size());
        List<LoggedRequest> patches = journal("PATCH", "/credentials/");
        assertEquals(5, patches.size());
        assertTrue(patches.get(0).getBodyAsString().contains("SUSPENDED"));
        assertTrue(patches.get(4).getBodyAsString().contains("revoked"));
        assertTrue(journal("PUT", "/usersroles/users/u1").get(0).getBodyAsString().contains("\"enabled\":false"));
        assertEquals("user-op1", journal("PUT", "/usersroles/users/u1").get(0).getHeader("X-Simpl-Operator-Id"));
        String location = r.raw().headers().firstValue("Location").orElseThrow();
        Res g = call("GET", location, "op1", null, null, null);
        assertEquals(200, g.status());
        assertEquals(r.body().path("id"), g.body().path("id"));
        jobs.relay();
        assertEquals("SENT", call("GET", location, "op1", null, null, null).body().path("notification").asString());
        participant(pid, "OFFBOARDED", false, "", "");
        assertEquals("invalidState", offboard(pid, "op1").type());
        assertEquals(404, call("GET", "/v1/participants/" + pid() + "/offboardings/" + r.body().path("id").asString(),
                "op1", null, null, null).status());
    }

    @Test
    void failedChecksStopAndCannotBeForced() throws Exception {
        String pid = pid();
        participant(pid, "ACTIVE", false, "\"PROVIDER\"", agent("a-" + pid.substring(0, 8) + ".example", "VALID"));
        when(agents.activeContracts(any(), anySet(), any())).thenReturn(2);
        stub(get("/catalogue/v1/participants/" + pid + "/activeResourceDescriptionSummary"), 200,
                "{\"participantId\":\"" + pid + "\",\"active\":3,\"countedAt\":\"2026-12-04T10:00:00Z\"}");
        Res r = offboard(pid, "op1");
        assertEquals("STOPPED", r.body().path("result").asString());
        assertEquals(2, r.body().path("checks").get(0).path("activeCount").asInt());
        assertEquals(3, r.body().path("checks").get(1).path("activeCount").asInt());
        assertEquals("NOT_APPLICABLE", r.body().path("notification").asString());
        assertTrue(journal("PUT", "/status").isEmpty());
        assertEquals("invalidState", forced(pid, "op1").type());
    }

    @Test
    void neverHeldCredentialCompletesWithNotApplicable() throws Exception {
        String pid = pid();
        participant(pid, "ACTIVE", false, "\"PROVIDER\"", "");
        for (String s : List.of("VALID", "SUSPENDED", "REVOKED", "EXPIRED")) {
            creds(pid, s);
        }
        users(pid);
        Res r = offboard(pid, "op1");
        assertEquals("COMPLETED", r.body().path("result").asString(), r.raw().body());
        assertEquals("NOT_APPLICABLE", r.body().path("checks").get(0).path("outcome").asString());
        assertEquals("NOT_APPLICABLE", r.body().path("checks").get(1).path("outcome").asString());
        assertTrue(journal("GET", "/catalogue/").isEmpty());
    }

    @Test
    void failedRevocationInterruptsAndRepeatCompletes() throws Exception {
        String pid = pid();
        consumerWithAgent(pid, 0);
        creds(pid, "VALID", "r1", "r2", "r3");
        creds(pid, "SUSPENDED");
        users(pid, "u9");
        stub(patch(IDP + "/credentials/r2").withRequestBody(com.github.tomakehurst.wiremock.client.WireMock
                .containing("REVOKED")), 503, "{}");
        Res r = offboard(pid, "op1");
        assertEquals("INTERRUPTED", r.body().path("result").asString(), r.raw().body());
        assertEquals(2, r.body().path("revokedCredentials").asInt());
        assertEquals(1, r.body().path("failedRevocations").asInt());
        assertTrue(journal("GET", "/tier1Users").isEmpty());
        participant(pid, "OFFBOARDING", false, "\"CONSUMER\"", agent("a-" + pid.substring(0, 8) + ".example", "VALID"));
        WM.stubFor(patch(urlPathMatching(IDP + "/credentials/r2")).atPriority(1).willReturn(okJson("{}")));
        creds(pid, "VALID");
        creds(pid, "SUSPENDED", "r2");
        stub(get("/usersroles/users/u9"), 200, "{\"id\":\"u9\",\"enabled\":true}");
        stub(put("/usersroles/users/u9"), 503, "{}");
        Res again = offboard(pid, "op2");
        assertEquals("INTERRUPTED", again.body().path("result").asString(), again.raw().body());
        assertEquals(1, again.body().path("failedAccounts").asInt());
        assertEquals(0, again.body().path("checks").size());
        stub(put("/usersroles/users/u9"), 204, "");
        Res third = offboard(pid, "op2");
        assertEquals("COMPLETED", third.body().path("result").asString(), third.raw().body());
        assertEquals("user-op2", third.body().path("requestedBy").asString());
    }

    @Test
    void forcedFlowWithFourEyes() throws Exception {
        String pid = pid();
        consumerWithAgent(pid, null);
        creds(pid, "VALID", "f1");
        creds(pid, "SUSPENDED");
        users(pid);
        assertEquals("NOT_POSSIBLE", offboard(pid, "op1").body().path("checks").get(0).path("outcome").asString());
        Res req = forced(pid, "op1");
        assertEquals(201, req.status(), req.raw().body());
        assertEquals("PENDING", req.body().path("state").asString());
        assertEquals("resourceInUse", forced(pid, "op2").type());
        String base = "/v1/participants/" + pid + "/forcedOffboardingRequests/" + req.body().path("id").asString();
        Res cancel = call("POST", base + "/cancellation", "op2", null, null, null);
        assertEquals("CANCELLED", cancel.body().path("state").asString());
        assertEquals("invalidState", call("POST", base + "/cancellation", "op1", null, null, null).type());
        assertEquals("invalidState", call("POST", base + "/confirmation", "op1", null, null, null).type());
        Res req2 = forced(pid, "op1");
        String base2 = "/v1/participants/" + pid + "/forcedOffboardingRequests/" + req2.body().path("id").asString();
        assertEquals("sameOperator", call("POST", base2 + "/confirmation", "op1", null, null, null).type());
        Res done = call("POST", base2 + "/confirmation", "op2", null, null, null);
        assertEquals(201, done.status(), done.raw().body());
        assertEquals("FORCED", done.body().path("result").asString());
        assertEquals("user-op1", done.body().path("forcedRequest").path("requestedBy").asString());
        Res list = call("GET", "/v1/participants/" + pid + "/forcedOffboardingRequests?states=CONFIRMED,CANCELLED", "op1",
                null, null, null);
        assertEquals(2, list.body().path("items").size());
        assertEquals(400, call("GET", "/v1/participants/" + pid + "/forcedOffboardingRequests?states=NOPE", "op1", null,
                null, null).status());
        assertEquals(404, call("POST", "/v1/participants/" + pid + "/forcedOffboardingRequests/" + pid()
                + "/confirmation", "op2", null, null, null).status());
    }

    @Test
    void pendingRequestExpiresAfterThreeWorkingDays() throws Exception {
        String pid = pid();
        consumerWithAgent(pid, null);
        offboard(pid, "op1");
        Res req = forced(pid, "op1");
        clock.set(Instant.now().plus(java.time.Duration.ofDays(10)));
        jobs.expire();
        Res list = call("GET", "/v1/participants/" + pid + "/forcedOffboardingRequests", "op1", null, null, null);
        assertEquals("EXPIRED", list.body().path("items").get(0).path("state").asString());
        assertEquals("invalidState", call("POST", "/v1/participants/" + pid + "/forcedOffboardingRequests/"
                + req.body().path("id").asString() + "/confirmation", "op2", null, null, null).type());
    }

    @Test
    void refusalsFollowTheD5Order() throws Exception {
        String pid = pid();
        String path = "/v1/participants/" + pid + "/offboardings";
        String body = "{\"reason\":\"Participant asked to leave, case GA-2026-114.\"}";
        assertEquals(401, call("POST", path, null, body, "application/json", null).status());
        assertEquals(401, call("POST", path, "bad", body, "application/json", null).status());
        assertEquals(403, call("POST", "/v1/participants/x/offboardings", "notary", body, "application/json", null).status());
        assertEquals("unsupportedMediaType", call("POST", path, "op1", "x", "text/plain", null).type());
        assertEquals("unsupportedMediaType", call("POST", path, "op1", "x", "multipart/form-data", null).type());
        assertEquals("payloadTooLarge", call("POST", path, "op1", "{\"reason\":\"" + "x".repeat(17000) + "\"}",
                "application/json", null).type());
        assertEquals("invalidInput", call("POST", path, "op1", null, null, null).type());
        assertEquals("invalidInput", call("POST", path, "op1", "{bad", "application/json", null).type());
        assertEquals("invalidInput", call("POST", path, "op1", "[]", "application/json", null).type());
        assertEquals("invalidInput", call("POST", path, "op1", "{\"reason\":\"" + "x".repeat(30) + "\",\"x\":1}",
                "application/json", null).type());
        assertEquals("invalidInput", call("POST", path, "op1", "{\"reason\":5}", "application/json", null).type());
        assertEquals("notAcceptable", call("POST", path, "op1", body, "application/json", "text/html").type());
        assertEquals("invalidInput", call("POST", "/v1/participants/xyz/offboardings", "op1", body,
                "application/json", null).type());
        assertEquals("resourceNotFound", call("POST", path, "op1", body, "application/json", null).type());
        Res m = call("DELETE", path, "op1", null, null, null);
        assertEquals("methodNotAllowed", m.type());
        assertEquals(Problems().keySet(), iterable(m.body()));
        assertEquals("methodNotAllowed", call("PUT", "/v1/participants/" + pid + "/forcedOffboardingRequests", "op1",
                null, null, null).type());
        assertEquals(404, call("GET", "/v1/nothing", "op1", null, null, null).status());
        assertEquals("invalidInput", call("GET", path + "/nope", "op1", null, null, null).type());
        assertEquals("notAcceptable", call("GET", path + "/" + pid(), "op1", null, null, "text/html").type());
        participant(pid, "OFFBOARDED", false, "", "");
        assertEquals("invalidState", offboard(pid, "op1").type());
        String g = pid();
        participant(g, "ACTIVE", true, "", "");
        assertEquals("invalidState", offboard(g, "op1").type());
        assertEquals("invalidState", forced(g, "op1").type());
        String down = pid();
        stub(get(IDP + "/participants/" + down), 500, "{}");
        assertEquals("dependencyUnavailable", offboard(down, "op1").type());
        assertEquals("dependencyUnavailable", forced(down, "op1").type());
        assertEquals(404, call("GET", "/v1/participants/" + pid() + "/forcedOffboardingRequests", "op1", null, null,
                null).status());
        assertEquals(200, call("GET", "/v1/openapi.yaml", null, null, null, null).status());
    }

    static Map<String, Object> Problems() {
        return Map.of("type", 1, "title", 1, "status", 1, "detail", 1, "instance", 1);
    }

    static java.util.Set<String> iterable(JsonNode n) {
        return new java.util.HashSet<>(n.propertyNames());
    }

    @Test
    void markFailureWithActiveReadBackAnswers503AndVoids() throws Exception {
        String pid = pid();
        consumerWithAgent(pid, 0);
        stub(put(IDP + "/participants/" + pid + "/status"), 503, "{}");
        Res r = offboard(pid, "op1");
        assertEquals("dependencyUnavailable", r.type());
        assertTrue(journal("PATCH", "/credentials/").isEmpty());
    }

    @Test
    void recoveryClosesAnOpenAttemptFromTheStatusReadBack() throws Exception {
        String pid = pid();
        String id = UUID.randomUUID().toString();
        store.writeStart(new Store.Start(id, pid, "user-op1", Instant.now(), "Recovered reason of the test case.",
                List.of(), new ForcedSummary(pid(), "a", "b", "r"), UUID.randomUUID().toString(), "ACME"), "x@y.example");
        participant(pid, "OFFBOARDED", false, "", "");
        Thread.sleep(2500);
        jobs.recover();
        Res g = call("GET", "/v1/participants/" + pid + "/offboardings/" + id, "op1", null, null, null);
        assertEquals(200, g.status(), g.raw().body());
        assertTrue(g.body().path("recovered").asBoolean());
        assertEquals("FORCED", g.body().path("result").asString());
        String other = pid();
        String id2 = UUID.randomUUID().toString();
        store.writeStart(new Store.Start(id2, other, "user-op1", Instant.now(), "Recovered reason of the test case.",
                List.of(), null, UUID.randomUUID().toString(), "ACME"), null);
        participant(other, "ACTIVE", false, "", "");
        Thread.sleep(2500);
        jobs.recover();
        assertEquals(404, call("GET", "/v1/participants/" + other + "/offboardings/" + id2, "op1", null, null, null).status());
    }

    @Test
    void managementPortServesHealthMetricsAndTestClock() throws Exception {
        HttpResponse<String> h = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + MGMT
                + "/health/liveness")).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, h.statusCode());
        HttpResponse<String> m = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + MGMT + "/metrics"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertTrue(m.body().contains("offboarding_refused_requests") || m.statusCode() == 200);
        HttpResponse<String> c = http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + MGMT + "/test/clock"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString("{\"instant\":\"2026-12-05T09:00:00Z\"}")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, c.statusCode());
        assertTrue(clock.now().isBefore(Instant.parse("2026-12-05T10:00:00Z")));
        http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + MGMT + "/test/clock")).DELETE().build(),
                HttpResponse.BodyHandlers.ofString());
        assertFalse(clock.now().isBefore(Instant.parse("2026-12-05T10:00:00Z")));
        assertEquals(404, call("GET", "/health/liveness", null, null, null, null).status());
    }
}
