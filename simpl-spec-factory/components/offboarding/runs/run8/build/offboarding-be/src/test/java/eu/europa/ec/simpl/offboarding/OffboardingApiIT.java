package eu.europa.ec.simpl.offboarding;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.config.DomainClock;
import eu.europa.ec.simpl.offboarding.domain.AgentAnswer;
import eu.europa.ec.simpl.offboarding.domain.AttemptRecord;
import eu.europa.ec.simpl.offboarding.job.OffboardingJobs;
import eu.europa.ec.simpl.offboarding.job.RecoveryJob;
import eu.europa.ec.simpl.offboarding.store.AttemptStore;
import eu.europa.ec.simpl.offboarding.store.LockStore;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Black-box style tests of the API over HTTP, with the real store and stubbed neighbours. */
class OffboardingApiIT extends IntegrationTestBase {

    static final JsonMapper JSON = JsonMapper.builder().build();
    static final String REASON = "{\"reason\":\"Participant asked to leave the data space, case 2026-17.\"}";
    static final String OPERATOR = token("operator1", List.of("IATTR_M"));
    static final String OPERATOR2 = token("operator2", List.of("IATTR_M"));

    @LocalServerPort
    int port;

    @Autowired
    DomainClock clock;

    @Autowired
    OffboardingJobs jobs;

    @Autowired
    RecoveryJob recovery;

    @Autowired
    AttemptStore attempts;

    @Autowired
    LockStore locks;

    final HttpClient http = HttpClient.newHttpClient();
    UUID participant;

    @BeforeEach
    void participantStubs() {
        participant = UUID.randomUUID();
        when(agents.activeContracts(any(), anySet(), any())).thenReturn(AgentAnswer.count(0, 0));
    }

    @AfterEach
    void resetClock() {
        clock.reset();
    }

    // ---------- helpers ----------

    HttpResponse<String> call(String method, String path, String token, String contentType, String body)
            throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(90));
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        if (contentType != null) {
            b.header("Content-Type", contentType);
        }
        b.method(
                method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> offboard(String token) throws Exception {
        return call("POST", "/v1/participants/" + participant + "/offboardings", token, "application/json", REASON);
    }

    static JsonNode json(HttpResponse<String> r) {
        return JSON.readTree(r.body());
    }

    void participantIs(String status, String agentsJson, boolean authority) {
        String body = "{\"id\":\"" + participant + "\",\"organization\":\"ACME Corp\","
                + "\"applicantEmail\":\"legal@acme.example\",\"isAuthority\":" + authority + ",\"status\":\""
                + status + "\",\"participantRoles\":[\"CONSUMER\",\"PROVIDER\"],\"agents\":" + agentsJson + "}";
        NEIGHBOURS.stubFor(get(urlPathEqualTo("/idp/tier1/v2/participants/" + participant))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));
        NEIGHBOURS.stubFor(get(urlPathEqualTo("/idp/tier1/v2/participants/" + participant + "/status"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"status\":\"" + status + "\"}")));
    }

    static final String ONE_AGENT =
            "[{\"tier2Fqdn\":\"agent-01.example\",\"credentialId\":\"zQmAgent1\",\"credentialStatus\":\"VALID\"}]";

    void changesSucceed(UUID user) {
        NEIGHBOURS.stubFor(
                get(urlPathEqualTo("/catalogue/v1/participants/" + participant + "/activeResourceDescriptionSummary"))
                        .willReturn(aResponse()
                                .withHeader("Content-Type", "application/json")
                                .withBody("{\"participantId\":\"" + participant
                                        + "\",\"active\":0,\"countedAt\":\"2026-12-01T10:00:00Z\"}")));
        NEIGHBOURS.stubFor(put(urlPathEqualTo("/idp/tier1/v2/participants/" + participant + "/status"))
                .willReturn(aResponse().withStatus(200)));
        credentials("VALID", "[{\"credentialId\":\"cred-1\",\"status\":\"VALID\"}]");
        credentials("SUSPENDED", "[{\"credentialId\":\"cred-2\",\"status\":\"SUSPENDED\"}]");
        NEIGHBOURS.stubFor(get(urlPathEqualTo("/idp/tier1/v2/credentials/cred-1"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"credentialId\":\"cred-1\",\"status\":\"SUSPENDED\"}")));
        NEIGHBOURS.stubFor(get(urlPathEqualTo("/idp/tier1/v2/credentials/cred-2"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"credentialId\":\"cred-2\",\"status\":\"SUSPENDED\"}")));
        NEIGHBOURS.stubFor(patch(urlPathEqualTo("/idp/tier1/v2/credentials/cred-1"))
                .willReturn(aResponse().withStatus(200)));
        NEIGHBOURS.stubFor(patch(urlPathEqualTo("/idp/tier1/v2/credentials/cred-2"))
                .willReturn(aResponse().withStatus(200)));
        NEIGHBOURS.stubFor(get(urlPathEqualTo("/onboarding/v1/participants/" + participant + "/tier1Users"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"participantId\":\"" + participant + "\",\"recordedBy\":\"ONBOARDING\","
                                + "\"userIds\":[\"" + user + "\"]}")));
        NEIGHBOURS.stubFor(get(urlPathEqualTo("/usersroles/users/" + user))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"id\":\"" + user + "\",\"username\":\"rep1\",\"enabled\":true,"
                                + "\"federated\":false}")));
        NEIGHBOURS.stubFor(put(urlPathEqualTo("/usersroles/users/" + user))
                .willReturn(aResponse().withStatus(200)));
    }

    void credentials(String status, String items) {
        NEIGHBOURS.stubFor(get(urlPathEqualTo("/idp/tier1/v2/participants/" + participant + "/credentials"))
                .withQueryParam("status", equalTo(status))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"items\":" + items + ",\"page\":0,\"pageSize\":100}")));
    }

    // ---------- refusal order ----------

    @Test
    void refusesWithoutTokenThenWithoutRoleThenUnknownPathThenMethod() throws Exception {
        HttpResponse<String> noToken = call("GET", "/v1/nothing", null, null, null);
        assertThat(noToken.statusCode()).isEqualTo(401);
        assertThat(noToken.headers().firstValue("Content-Type"))
                .hasValueSatisfying(v -> assertThat(v).startsWith("application/problem+json"));
        assertThat(json(noToken).get("type").asString()).endsWith(":authenticationRequired");
        assertThat(json(noToken).propertyNames()).containsExactly("type", "title", "status", "detail", "instance");

        assertThat(call("GET", "/v1/nothing", token("other1", List.of("SD_PUBLISHER")), null, null)
                        .statusCode())
                .isEqualTo(403);
        assertThat(call("GET", "/v1/nothing", OPERATOR, null, null).statusCode())
                .isEqualTo(404);

        HttpResponse<String> method =
                call("DELETE", "/v1/participants/" + participant + "/forcedOffboardingRequests", OPERATOR, null, null);
        assertThat(method.statusCode()).isEqualTo(405);
        assertThat(method.headers().firstValue("Allow")).hasValue("GET, POST");
        assertThat(call("TRACE", "/v1/participants/" + participant + "/offboardings", OPERATOR, null, null)
                        .statusCode())
                .isEqualTo(405);
    }

    @Test
    void refusesWrongAudienceExpiredAndOtherIssuer() throws Exception {
        String path = "/v1/participants/" + participant + "/offboardings/" + UUID.randomUUID();
        assertThat(call(
                                "GET",
                                path,
                                token(
                                        "operator1",
                                        List.of("IATTR_M"),
                                        "other",
                                        ISSUER,
                                        Instant.now().plusSeconds(60)),
                                null,
                                null)
                        .statusCode())
                .isEqualTo(401);
        assertThat(call(
                                "GET",
                                path,
                                token(
                                        "operator1",
                                        List.of("IATTR_M"),
                                        "offboarding-be",
                                        ISSUER,
                                        Instant.now().minusSeconds(1)),
                                null,
                                null)
                        .statusCode())
                .isEqualTo(401);
        assertThat(call(
                                "GET",
                                path,
                                token(
                                        "operator1",
                                        List.of("IATTR_M"),
                                        "offboarding-be",
                                        "http://other/realms/other",
                                        Instant.now().plusSeconds(60)),
                                null,
                                null)
                        .statusCode())
                .isEqualTo(401);
        assertThat(call("GET", path, "not-a-jwt", null, null).statusCode()).isEqualTo(401);
    }

    @Test
    void refusesMediaTypeSizeAcceptAndInput() throws Exception {
        String path = "/v1/participants/" + participant + "/offboardings";
        assertThat(call("POST", path, OPERATOR, "text/plain", REASON).statusCode())
                .isEqualTo(415);
        assertThat(call("POST", path, OPERATOR, "multipart/form-data", REASON).statusCode())
                .isEqualTo(415);
        String big = "{\"reason\":\"" + "x".repeat(20_000) + "\"}";
        assertThat(call("POST", path, OPERATOR, "application/json", big).statusCode())
                .isEqualTo(413);

        HttpRequest notAcceptable = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Authorization", "Bearer " + OPERATOR)
                .header("Content-Type", "application/json")
                .header("Accept", "text/html")
                .POST(HttpRequest.BodyPublishers.ofString(REASON))
                .build();
        assertThat(http.send(notAcceptable, HttpResponse.BodyHandlers.ofString())
                        .statusCode())
                .isEqualTo(406);

        assertThat(call("POST", "/v1/participants/not-a-uuid/offboardings", OPERATOR, "application/json", REASON)
                        .statusCode())
                .isEqualTo(400);
        assertThat(call("POST", path, OPERATOR, "application/json", "{\"reason\":\"too short\"}")
                        .statusCode())
                .isEqualTo(400);
        assertThat(call("POST", path, OPERATOR, "application/json", "{\"reason\":\"" + " ".repeat(30) + "\"}")
                        .statusCode())
                .isEqualTo(400);
        assertThat(call(
                                "POST",
                                path,
                                OPERATOR,
                                "application/json",
                                "{\"reason\":\"Participant asked to leave the space.\",\"x\":1}")
                        .statusCode())
                .isEqualTo(400);
        assertThat(call("POST", path, OPERATOR, "application/json", "[1]").statusCode())
                .isEqualTo(400);
        assertThat(call("POST", path, OPERATOR, "application/json", "{bad").statusCode())
                .isEqualTo(400);
        assertThat(call("POST", path, OPERATOR, null, null).statusCode()).isEqualTo(400);
        assertThat(call("POST", path, OPERATOR, "application/json", "{\"reason\":5}")
                        .statusCode())
                .isEqualTo(400);
        assertThat(call(
                                "GET",
                                "/v1/participants/" + participant + "/forcedOffboardingRequests?states=FOO",
                                OPERATOR,
                                null,
                                null)
                        .statusCode())
                .isEqualTo(400);
        assertThat(call(
                                "GET",
                                "/v1/participants/" + participant + "/forcedOffboardingRequests?states=PENDING,PENDING",
                                OPERATOR,
                                null,
                                null)
                        .statusCode())
                .isEqualTo(400);
        assertThat(call(
                                "GET",
                                "/v1/participants/" + participant + "/offboardings/" + UUID.randomUUID(),
                                OPERATOR,
                                "bad;;type",
                                null)
                        .statusCode())
                .isEqualTo(400);
    }

    @Test
    void servesTheOpenApiDocumentWithoutToken() throws Exception {
        HttpResponse<String> r = call("GET", "/v1/openapi.yaml", null, null, null);
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.body()).contains("offboardParticipant");
        assertThat(call("POST", "/v1/openapi.yaml", OPERATOR, null, null).statusCode())
                .isEqualTo(405);
    }

    @Test
    void echoesAValidCorrelationIdAndReplacesAnInvalidOne() throws Exception {
        HttpRequest valid = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v1/openapi.yaml"))
                .header("X-Correlation-Id", "abc-123")
                .header("traceparent", "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01")
                .build();
        assertThat(http.send(valid, HttpResponse.BodyHandlers.ofString())
                        .headers()
                        .firstValue("X-Correlation-Id"))
                .hasValue("abc-123");
        HttpRequest invalid = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v1/openapi.yaml"))
                .header("X-Correlation-Id", "bad id!")
                .build();
        assertThat(http.send(invalid, HttpResponse.BodyHandlers.ofString())
                        .headers()
                        .firstValue("X-Correlation-Id"))
                .hasValueSatisfying(v -> assertThat(v).isNotEqualTo("bad id!").hasSize(36));
    }

    // ---------- offboardParticipant ----------

    @Test
    void completesAnOffboardingAndRecordsIt() throws Exception {
        participantIs("ACTIVE", ONE_AGENT, false);
        UUID user = UUID.randomUUID();
        changesSucceed(user);

        HttpResponse<String> r = offboard(OPERATOR);
        assertThat(r.statusCode()).as(r.body()).isEqualTo(201);
        JsonNode body = json(r);
        assertThat(body.get("result").asString()).isEqualTo("COMPLETED");
        assertThat(body.get("participant").get("status").asString()).isEqualTo("OFFBOARDED");
        assertThat(body.get("revokedCredentials").asInt()).isEqualTo(2);
        assertThat(body.get("disabledAccounts").asInt()).isEqualTo(1);
        assertThat(body.get("disabledUserIds").get(0).asString()).isEqualTo(user.toString());
        assertThat(body.get("notification").asString()).isEqualTo("QUEUED");
        assertThat(body.get("checks")).hasSize(2);
        String id = body.get("id").asString();
        assertThat(r.headers().firstValue("Location"))
                .hasValue("/v1/participants/" + participant + "/offboardings/" + id);
        NEIGHBOURS.verify(2, patchRequestedFor(urlPathEqualTo("/idp/tier1/v2/credentials/cred-1")));
        NEIGHBOURS.verify(putRequestedFor(urlPathEqualTo("/usersroles/users/" + user)));

        HttpResponse<String> read =
                call("GET", "/v1/participants/" + participant + "/offboardings/" + id, OPERATOR, null, null);
        assertThat(read.statusCode()).isEqualTo(200);
        assertThat(json(read).get("result").asString()).isEqualTo("COMPLETED");
        assertThat(call("GET", "/v1/participants/" + UUID.randomUUID() + "/offboardings/" + id, OPERATOR, null, null)
                        .statusCode())
                .isIn(404, 503);

        jobs.relay();
        assertThat(jdbc.queryForObject("SELECT state FROM email_outbox WHERE attempt_id = ?::uuid", String.class, id))
                .isEqualTo("QUEUED");
    }

    @Test
    void stopsWhenACheckFindsSomethingActive() throws Exception {
        participantIs("ACTIVE", ONE_AGENT, false);
        changesSucceed(UUID.randomUUID());
        when(agents.activeContracts(eq("agent-01.example"), anySet(), any())).thenReturn(AgentAnswer.count(1, 1));
        HttpResponse<String> r = offboard(OPERATOR);
        assertThat(r.statusCode()).isEqualTo(201);
        JsonNode body = json(r);
        assertThat(body.get("result").asString()).isEqualTo("STOPPED");
        assertThat(body.get("checks").get(0).get("outcome").asString()).isEqualTo("FAILED");
        assertThat(body.get("checks").get(0).get("activeCount").asInt()).isEqualTo(2);
        assertThat(body.get("notification").asString()).isEqualTo("NOT_APPLICABLE");
        // A forced request needs a NOT_POSSIBLE check and no FAILED one.
        assertThat(call(
                                "POST",
                                "/v1/participants/" + participant + "/forcedOffboardingRequests",
                                OPERATOR,
                                "application/json",
                                REASON)
                        .statusCode())
                .isEqualTo(409);
    }

    @Test
    void interruptsWhenARevocationFails() throws Exception {
        participantIs("ACTIVE", ONE_AGENT, false);
        changesSucceed(UUID.randomUUID());
        NEIGHBOURS.stubFor(patch(urlPathEqualTo("/idp/tier1/v2/credentials/cred-2"))
                .willReturn(aResponse().withStatus(400)));
        HttpResponse<String> r = offboard(OPERATOR);
        assertThat(r.statusCode()).isEqualTo(201);
        JsonNode body = json(r);
        assertThat(body.get("result").asString()).isEqualTo("INTERRUPTED");
        assertThat(body.get("failedRevocations").asInt()).isEqualTo(1);
        assertThat(body.get("revokedCredentials").asInt()).isEqualTo(1);
        assertThat(body.get("participant").get("status").asString()).isEqualTo("OFFBOARDING");
    }

    @Test
    void refusesOffboardedAuthorityUnknownAndUnreachable() throws Exception {
        participantIs("OFFBOARDED", "[]", false);
        HttpResponse<String> closed = offboard(OPERATOR);
        assertThat(closed.statusCode()).isEqualTo(409);
        assertThat(json(closed).get("type").asString()).endsWith(":invalidState");

        participantIs("ACTIVE", "[]", true);
        assertThat(offboard(OPERATOR).statusCode()).isEqualTo(409);

        participant = UUID.randomUUID();
        NEIGHBOURS.stubFor(get(urlPathEqualTo("/idp/tier1/v2/participants/" + participant))
                .willReturn(aResponse().withStatus(404)));
        assertThat(offboard(OPERATOR).statusCode()).isEqualTo(404);
        assertThat(call("GET", "/v1/participants/" + participant + "/forcedOffboardingRequests", OPERATOR, null, null)
                        .statusCode())
                .isEqualTo(404);

        participant = UUID.randomUUID();
        NEIGHBOURS.stubFor(get(urlPathEqualTo("/idp/tier1/v2/participants/" + participant))
                .willReturn(aResponse().withStatus(500)));
        HttpResponse<String> down = offboard(OPERATOR);
        assertThat(down.statusCode()).isEqualTo(503);
        assertThat(json(down).get("type").asString()).endsWith(":dependencyUnavailable");
    }

    @Test
    void refusesWhileTheParticipantIsLocked() throws Exception {
        participantIs("ACTIVE", "[]", false);
        UUID token = locks.tryAcquire(participant, Duration.ofSeconds(60)).orElseThrow();
        try {
            HttpResponse<String> r = offboard(OPERATOR);
            assertThat(r.statusCode()).isEqualTo(409);
            assertThat(json(r).get("type").asString()).endsWith(":resourceInUse");
        } finally {
            locks.release(participant, token);
        }
    }

    @Test
    void noAgentsAndNoCredentialsIsNotApplicable() throws Exception {
        participantIs("ACTIVE", "[]", false);
        changesSucceed(UUID.randomUUID());
        for (String status : List.of("VALID", "SUSPENDED", "REVOKED", "EXPIRED")) {
            credentials(status, "[]");
        }
        HttpResponse<String> r = offboard(OPERATOR);
        JsonNode body = json(r);
        assertThat(body.get("result").asString()).as(r.body()).isEqualTo("COMPLETED");
        assertThat(body.get("checks").get(0).get("outcome").asString()).isEqualTo("NOT_APPLICABLE");
        assertThat(body.get("checks").get(1).get("outcome").asString()).isEqualTo("NOT_APPLICABLE");
    }

    // ---------- forced requests ----------

    @Test
    void forcedRequestFlowWithFourEyes() throws Exception {
        participantIs("ACTIVE", ONE_AGENT, false);
        changesSucceed(UUID.randomUUID());
        when(agents.activeContracts(eq("agent-01.example"), anySet(), any())).thenReturn(AgentAnswer.notPossible());
        HttpResponse<String> stopped = offboard(OPERATOR);
        assertThat(json(stopped).get("result").asString()).isEqualTo("STOPPED");
        assertThat(json(stopped).get("checks").get(0).get("outcome").asString()).isEqualTo("NOT_POSSIBLE");

        String base = "/v1/participants/" + participant + "/forcedOffboardingRequests";
        HttpResponse<String> created = call("POST", base, OPERATOR, "application/json", REASON);
        assertThat(created.statusCode()).as(created.body()).isEqualTo(201);
        String requestId = json(created).get("id").asString();
        assertThat(json(created).get("state").asString()).isEqualTo("PENDING");
        assertThat(created.headers().firstValue("Location")).hasValue(base + "/" + requestId);
        assertThat(call("POST", base, OPERATOR2, "application/json", REASON).statusCode())
                .isEqualTo(409);

        HttpResponse<String> list = call("GET", base + "?states=PENDING&other=1", OPERATOR, null, null);
        assertThat(json(list).get("items")).hasSize(1);

        HttpResponse<String> same = call("POST", base + "/" + requestId + "/confirmation", OPERATOR, null, null);
        assertThat(same.statusCode()).isEqualTo(409);
        assertThat(json(same).get("type").asString()).endsWith(":sameOperator");

        HttpResponse<String> confirmed = call("POST", base + "/" + requestId + "/confirmation", OPERATOR2, null, null);
        assertThat(confirmed.statusCode()).as(confirmed.body()).isEqualTo(201);
        assertThat(json(confirmed).get("result").asString()).isEqualTo("FORCED");
        assertThat(json(confirmed).get("forcedRequest").get("confirmedBy").asString())
                .isEqualTo("operator2");

        HttpResponse<String> again = call("POST", base + "/" + requestId + "/confirmation", OPERATOR, null, null);
        assertThat(json(again).get("type").asString()).endsWith(":invalidState");
        HttpResponse<String> after = call("GET", base, OPERATOR, null, null);
        assertThat(json(after).get("items").get(0).get("state").asString()).isEqualTo("CONFIRMED");
    }

    @Test
    void forcedRequestCanBeCancelledAndExpires() throws Exception {
        participantIs("ACTIVE", ONE_AGENT, false);
        changesSucceed(UUID.randomUUID());
        when(agents.activeContracts(eq("agent-01.example"), anySet(), any())).thenReturn(AgentAnswer.notPossible());
        offboard(OPERATOR);
        String base = "/v1/participants/" + participant + "/forcedOffboardingRequests";
        String first = json(call("POST", base, OPERATOR, "application/json", REASON))
                .get("id")
                .asString();
        HttpResponse<String> cancelled = call("POST", base + "/" + first + "/cancellation", OPERATOR, null, null);
        assertThat(cancelled.statusCode()).isEqualTo(200);
        assertThat(json(cancelled).get("state").asString()).isEqualTo("CANCELLED");
        assertThat(call("POST", base + "/" + first + "/cancellation", OPERATOR, null, null)
                        .statusCode())
                .isEqualTo(409);
        assertThat(call("POST", base + "/" + UUID.randomUUID() + "/cancellation", OPERATOR, null, null)
                        .statusCode())
                .isEqualTo(404);

        String second = json(call("POST", base, OPERATOR, "application/json", REASON))
                .get("id")
                .asString();
        clock.set(Instant.now().plus(Duration.ofDays(10)));
        jobs.expiry();
        HttpResponse<String> list = call("GET", base + "?states=EXPIRED", OPERATOR, null, null);
        assertThat(json(list).get("items").get(0).get("id").asString()).isEqualTo(second);
        assertThat(call("POST", base + "/" + second + "/confirmation", OPERATOR2, null, null)
                        .statusCode())
                .isEqualTo(409);
    }

    // ---------- jobs ----------

    @Test
    void recoveryClosesAnOpenAttemptOfAnOffboardedParticipant() {
        participantIs("OFFBOARDED", "[]", false);
        UUID attempt = UUID.randomUUID();
        attempts.writeStart(
                new AttemptStore.Start(
                        attempt,
                        participant,
                        "operator1",
                        Instant.now().minusSeconds(600),
                        "Participant asked to leave the data space.",
                        List.of(),
                        null,
                        UUID.randomUUID()),
                null,
                null);
        clock.set(Instant.now().plusSeconds(600));
        recovery.run();
        AttemptRecord record = attempts.find(participant, attempt).orElseThrow();
        assertThat(record.result().name()).isEqualTo("COMPLETED");
        assertThat(record.recovered()).isTrue();
        assertThat(record.notification().name()).isEqualTo("NO_ADDRESS");
    }

    @Test
    void recoveryClosesAnAttemptOfAnActiveParticipantVoid() {
        participantIs("ACTIVE", "[]", false);
        UUID attempt = UUID.randomUUID();
        attempts.writeStart(
                new AttemptStore.Start(
                        attempt,
                        participant,
                        "operator1",
                        Instant.now().minusSeconds(600),
                        "Participant asked to leave the data space.",
                        List.of(),
                        null,
                        UUID.randomUUID()),
                null,
                null);
        clock.set(Instant.now().plusSeconds(600));
        jobs.recovery();
        assertThat(attempts.find(participant, attempt)).isEmpty();
        assertThat(attempts.hasEnd(attempt)).isTrue();
    }

    @Test
    void jobsSurviveFailures() {
        jobs.retention();
        jobs.relay();
        jobs.expiry();
    }

    // ---------- management port ----------

    @Test
    void managementPortServesHealthMetricsAndTestClock() throws Exception {
        String m = "http://localhost:" + MANAGEMENT_PORT;
        assertThat(http.send(
                                HttpRequest.newBuilder(URI.create(m + "/health/liveness"))
                                        .build(),
                                HttpResponse.BodyHandlers.ofString())
                        .statusCode())
                .isEqualTo(200);
        assertThat(http.send(
                                HttpRequest.newBuilder(URI.create(m + "/health/readiness"))
                                        .build(),
                                HttpResponse.BodyHandlers.ofString())
                        .statusCode())
                .isEqualTo(200);
        String metrics = http.send(
                        HttpRequest.newBuilder(URI.create(m + "/metrics")).build(),
                        HttpResponse.BodyHandlers.ofString())
                .body();
        assertThat(metrics)
                .contains("offboarding_refused_requests_total")
                .contains("offboarding_attempts_total")
                .contains("offboarding_job_runs_total")
                .contains("operation=\"offboardParticipant\"");

        HttpResponse<String> set = http.send(
                HttpRequest.newBuilder(URI.create(m + "/test/clock"))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString("{\"instant\":\"2027-01-04T09:00:00Z\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(set.statusCode()).isEqualTo(200);
        assertThat(clock.instant())
                .isBetween(Instant.parse("2027-01-04T09:00:00Z"), Instant.parse("2027-01-04T09:01:00Z"));
        assertThat(http.send(
                                HttpRequest.newBuilder(URI.create(m + "/test/clock"))
                                        .header("Content-Type", "application/json")
                                        .PUT(HttpRequest.BodyPublishers.ofString("{\"instant\":\"later\"}"))
                                        .build(),
                                HttpResponse.BodyHandlers.ofString())
                        .statusCode())
                .isEqualTo(400);
        assertThat(http.send(
                                HttpRequest.newBuilder(URI.create(m + "/test/clock"))
                                        .DELETE()
                                        .build(),
                                HttpResponse.BodyHandlers.ofString())
                        .statusCode())
                .isEqualTo(204);
        // The test clock is not on the API port.
        assertThat(call("GET", "/test/clock", OPERATOR, null, null).statusCode())
                .isEqualTo(404);
        assertThat(call("GET", "/health/liveness", null, null, null).statusCode())
                .isEqualTo(401);
    }
}
