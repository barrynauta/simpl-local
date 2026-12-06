package eu.simpl.offboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OffboardingApiTest extends IntegrationBase {

    private static final String OP_A = "operator-a";
    private static final String OP_B = "operator-b";

    private String a() {
        return operator(OP_A);
    }

    private String b() {
        return operator(OP_B);
    }

    @Test
    void completedPath() {
        UUID p = participant(false, 0);
        Reply created = postJson("/v1/participants/" + p + "/offboardings", a(), reasonBody());
        assertThat(created.status()).isEqualTo(201);
        assertThat(created.header("Content-Type")).startsWith("application/json");
        var json = created.json();
        assertThat(json.get("result").asString()).isEqualTo("COMPLETED");
        assertThat(json.get("participant").get("status").asString()).isEqualTo("OFFBOARDED");
        assertThat(json.get("requestedBy").asString()).isEqualTo(OP_A);
        assertThat(json.get("disabledAccounts").asInt()).isEqualTo(1);
        assertThat(json.get("failedRevocations").asInt()).isZero();
        assertThat(json.get("checks")).hasSize(2);
        assertThat(json.get("checks").get(0).get("outcome").asString()).isEqualTo("NOT_APPLICABLE");
        String id = json.get("id").asString();
        assertThat(created.header("Location")).isEqualTo("/v1/participants/" + p + "/offboardings/" + id);

        Reply read = send("GET", "/v1/participants/" + p + "/offboardings/" + id, a(), null, null);
        assertThat(read.status()).isEqualTo(200);
        assertThat(read.json().get("id").asString()).isEqualTo(id);
        assertThat(read.json().get("result").asString()).isEqualTo("COMPLETED");

        assertThat(send("GET", "/v1/participants/" + p + "/offboardings/" + UUID.randomUUID(), a(), null, null).status()).isEqualTo(404);
        assertThat(send("GET", "/v1/participants/" + UUID.randomUUID() + "/offboardings/" + id, a(), null, null).status()).isEqualTo(404);
        assertThat(send("GET", "/v1/participants/" + p + "/offboardings/not-a-uuid", a(), null, null).status()).isEqualTo(400);
    }

    @Test
    void completedWithCredentialsRevoked() {
        UUID p = participant(true, 0);
        Reply created = postJson("/v1/participants/" + p + "/offboardings", a(), reasonBody());
        assertThat(created.status()).isEqualTo(201);
        var json = created.json();
        // no agents and a held credential: the contract check cannot be done
        assertThat(json.get("result").asString()).isEqualTo("STOPPED");
        assertThat(json.get("checks").get(0).get("outcome").asString()).isEqualTo("NOT_POSSIBLE");
        assertThat(json.get("checks").get(1).get("outcome").asString()).isEqualTo("PASSED");
    }

    @Test
    void stoppedWhenCatalogueReportsActive() {
        UUID p = participant(true, 3);
        Reply created = postJson("/v1/participants/" + p + "/offboardings", a(), reasonBody());
        assertThat(created.status()).isEqualTo(201);
        var json = created.json();
        assertThat(json.get("result").asString()).isEqualTo("STOPPED");
        assertThat(json.get("participant").get("status").asString()).isEqualTo("ACTIVE");
        assertThat(json.get("checks").get(1).get("outcome").asString()).isEqualTo("FAILED");
        assertThat(json.get("checks").get(1).get("activeCount").asInt()).isEqualTo(3);

        // a failed check can not be forced
        Reply forced = postJson("/v1/participants/" + p + "/forcedOffboardingRequests", a(), reasonBody());
        assertThat(forced.status()).isEqualTo(409);
    }

    @Test
    void unknownParticipantIs404AndUnavailableIs503() {
        UUID missing = UUID.randomUUID();
        WM.stubFor(get("/idp/participants/" + missing).willReturn(aResponse().withStatus(404)));
        Reply reply = postJson("/v1/participants/" + missing + "/offboardings", a(), reasonBody());
        assertThat(reply.status()).isEqualTo(404);
        assertThat(reply.json().get("type").asString()).isEqualTo("urn:problem-type:simpl:offboarding:resourceNotFound");
        assertThat(reply.header("Content-Type")).contains("application/problem+json");

        UUID down = UUID.randomUUID();
        WM.stubFor(get("/idp/participants/" + down).willReturn(aResponse().withStatus(500)));
        Reply unavailable = postJson("/v1/participants/" + down + "/offboardings", a(), reasonBody());
        assertThat(unavailable.status()).isEqualTo(503);
    }

    @Test
    void authorityAndOffboardedAreInvalidState() {
        UUID authority = UUID.randomUUID();
        WM.stubFor(get("/idp/participants/" + authority).willReturn(aResponse().withStatus(200)
                .withBody("{\"organization\":\"GA\",\"isAuthority\":true,\"status\":\"ACTIVE\",\"agents\":[]}")));
        assertThat(postJson("/v1/participants/" + authority + "/offboardings", a(), reasonBody()).status()).isEqualTo(409);
        UUID done = UUID.randomUUID();
        WM.stubFor(get("/idp/participants/" + done).willReturn(aResponse().withStatus(200)
                .withBody("{\"organization\":\"X\",\"isAuthority\":false,\"status\":\"OFFBOARDED\",\"agents\":[]}")));
        Reply reply = postJson("/v1/participants/" + done + "/offboardings", a(), reasonBody());
        assertThat(reply.status()).isEqualTo(409);
        assertThat(reply.json().get("type").asString()).endsWith("invalidState");
    }

    @Test
    void securityAndInputErrors() {
        UUID p = participant(false, 0);
        String path = "/v1/participants/" + p + "/offboardings";
        Reply noToken = postJson(path, null, reasonBody());
        assertThat(noToken.status()).isEqualTo(401);
        assertThat(noToken.header("WWW-Authenticate")).isEqualTo("Bearer");
        assertThat(noToken.json().get("type").asString()).endsWith("authenticationRequired");
        assertThat(postJson(path, "garbage", reasonBody()).status()).isEqualTo(401);
        assertThat(postJson(path, token("x", List.of("IATTR_M"), "other", new Date(System.currentTimeMillis() + 60_000), ISSUER), reasonBody()).status()).isEqualTo(401);
        assertThat(postJson(path, token("x", List.of("IATTR_M"), "offboarding-be", new Date(System.currentTimeMillis() + 60_000), "http://evil"), reasonBody()).status()).isEqualTo(401);
        assertThat(postJson(path, token("x", List.of("IATTR_M"), "offboarding-be", new Date(System.currentTimeMillis() - 5_000), ISSUER), reasonBody()).status()).isEqualTo(401);

        Reply forbidden = postJson(path, token("x", List.of("OTHER")), reasonBody());
        assertThat(forbidden.status()).isEqualTo(403);
        assertThat(forbidden.json().get("type").asString()).endsWith("accessDenied");

        Reply shortReason = postJson(path, a(), "{\"reason\":\"too short\"}");
        assertThat(shortReason.status()).isEqualTo(400);
        assertThat(shortReason.json().get("type").asString()).endsWith("invalidInput");
        assertThat(postJson(path, a(), "{}").status()).isEqualTo(400);
        assertThat(postJson(path, a(), "{\"reason\":5}").status()).isEqualTo(400);
        assertThat(postJson(path, a(), "{\"reason\":\"The participant asked to leave the data space\",\"x\":1}").status()).isEqualTo(400);
        assertThat(postJson(path, a(), "[]").status()).isEqualTo(400);
        assertThat(postJson(path, a(), "{not json").status()).isEqualTo(400);
        assertThat(send("POST", path, a(), "application/json", null).status()).isEqualTo(400);
        assertThat(postJson("/v1/participants/not-a-uuid/offboardings", a(), reasonBody()).status()).isEqualTo(400);

        Reply wrongType = send("POST", path, a(), "text/plain", reasonBody());
        assertThat(wrongType.status()).isEqualTo(415);
        assertThat(wrongType.json().get("type").asString()).endsWith("unsupportedMediaType");

        assertThat(postJson(path, a(), "{\"reason\":\"" + "x".repeat(20_000) + "\"}").status()).isEqualTo(413);
    }

    @Test
    void routingErrors() {
        UUID p = UUID.randomUUID();
        Reply notAllowed = send("PUT", "/v1/participants/" + p + "/offboardings", a(), "application/json", reasonBody());
        assertThat(notAllowed.status()).isEqualTo(405);
        assertThat(notAllowed.header("Allow")).isEqualTo("POST");
        assertThat(send("DELETE", "/v1/participants/" + p + "/forcedOffboardingRequests", a(), null, null).header("Allow")).contains("POST").contains("GET");
        assertThat(send("GET", "/v1/nothing", a(), null, null).status()).isEqualTo(404);
        assertThat(send("GET", "/v1/participants/" + p + "/forcedOffboardingRequests?states=BOGUS", a(), null, null).status()).isEqualTo(400);
        assertThat(send("GET", "/v1/participants/" + p + "/forcedOffboardingRequests?a=%C3%28", a(), null, null).status()).isEqualTo(400);
        assertThat(send("GET", "/v1/participants/" + p + "/offboardings/" + p, a(), null, null).status()).isNotEqualTo(405);
    }

    @Test
    void openApiIsPublic() {
        Reply reply = send("GET", "/v1/openapi.yaml", null, null, null);
        assertThat(reply.status()).isEqualTo(200);
        assertThat(reply.header("Content-Type")).startsWith("application/yaml");
        assertThat(reply.body()).contains("openapi:");
        assertThat(send("POST", "/v1/openapi.yaml", null, null, null).status()).isEqualTo(401);
    }

    @Test
    void forcedRequestFlow() {
        UUID p = participant(true, -1);
        String base = "/v1/participants/" + p;
        Reply none = postJson(base + "/forcedOffboardingRequests", a(), reasonBody());
        assertThat(none.status()).isEqualTo(409);

        Reply stopped = postJson(base + "/offboardings", a(), reasonBody());
        assertThat(stopped.json().get("result").asString()).isEqualTo("STOPPED");
        assertThat(stopped.json().get("checks").get(1).get("outcome").asString()).isEqualTo("NOT_POSSIBLE");

        Reply created = postJson(base + "/forcedOffboardingRequests", a(), reasonBody());
        assertThat(created.status()).isEqualTo(201);
        String requestId = created.json().get("id").asString();
        assertThat(created.json().get("state").asString()).isEqualTo("PENDING");
        assertThat(created.json().get("requestedBy").asString()).isEqualTo(OP_A);
        assertThat(created.json().get("basedOnOffboardingId").asString()).isEqualTo(stopped.json().get("id").asString());
        assertThat(Instant.parse(created.json().get("expiresAt").asString())).isAfter(Instant.parse(created.json().get("requestedAt").asString()));
        assertThat(created.header("Location")).isEqualTo(base + "/forcedOffboardingRequests/" + requestId);

        assertThat(postJson(base + "/forcedOffboardingRequests", b(), reasonBody()).status()).isEqualTo(409);

        Reply listed = send("GET", base + "/forcedOffboardingRequests", a(), null, null);
        assertThat(listed.status()).isEqualTo(200);
        assertThat(listed.json().get("items")).hasSize(1);
        assertThat(send("GET", base + "/forcedOffboardingRequests?states=PENDING", a(), null, null).json().get("items")).hasSize(1);
        assertThat(send("GET", base + "/forcedOffboardingRequests?states=CANCELLED", a(), null, null).json().get("items")).isEmpty();

        Reply same = postJson(base + "/forcedOffboardingRequests/" + requestId + "/confirmation", a(), null);
        assertThat(same.status()).isEqualTo(409);
        assertThat(same.json().get("type").asString()).endsWith("sameOperator");

        assertThat(postJson(base + "/forcedOffboardingRequests/" + UUID.randomUUID() + "/confirmation", b(), null).status()).isEqualTo(404);

        Reply confirmed = postJson(base + "/forcedOffboardingRequests/" + requestId + "/confirmation", b(), null);
        assertThat(confirmed.status()).isEqualTo(201);
        assertThat(confirmed.json().get("result").asString()).isEqualTo("FORCED");
        assertThat(confirmed.json().get("participant").get("status").asString()).isEqualTo("OFFBOARDED");
        assertThat(confirmed.json().get("forcedRequest").get("requestedBy").asString()).isEqualTo(OP_A);
        assertThat(confirmed.json().get("forcedRequest").get("confirmedBy").asString()).isEqualTo(OP_B);
        assertThat(confirmed.json().get("revokedCredentials").asInt()).isEqualTo(1);

        assertThat(postJson(base + "/forcedOffboardingRequests/" + requestId + "/confirmation", b(), null).status()).isEqualTo(409);
        Reply after = send("GET", base + "/forcedOffboardingRequests?states=CONFIRMED", a(), null, null);
        assertThat(after.json().get("items")).hasSize(1);
        assertThat(after.json().get("items").get(0).get("confirmedBy").asString()).isEqualTo(OP_B);
    }

    @Test
    void forcedRequestCancel() {
        UUID p = participant(true, -1);
        String base = "/v1/participants/" + p;
        assertThat(postJson(base + "/offboardings", a(), reasonBody()).json().get("result").asString()).isEqualTo("STOPPED");
        String requestId = postJson(base + "/forcedOffboardingRequests", a(), reasonBody()).json().get("id").asString();
        Reply cancelled = postJson(base + "/forcedOffboardingRequests/" + requestId + "/cancellation", b(), null);
        assertThat(cancelled.status()).isEqualTo(200);
        assertThat(cancelled.json().get("state").asString()).isEqualTo("CANCELLED");
        assertThat(cancelled.json().get("cancelledBy").asString()).isEqualTo(OP_B);
        assertThat(postJson(base + "/forcedOffboardingRequests/" + requestId + "/cancellation", b(), null).status()).isEqualTo(409);
        assertThat(postJson(base + "/forcedOffboardingRequests/" + requestId + "/confirmation", b(), null).status()).isEqualTo(409);
        assertThat(postJson(base + "/forcedOffboardingRequests/" + UUID.randomUUID() + "/cancellation", b(), null).status()).isEqualTo(404);
        // a new request can be made after a cancellation
        assertThat(postJson(base + "/forcedOffboardingRequests", a(), reasonBody()).status()).isEqualTo(201);
    }

    @Test
    void testClockDrivesExpiry() {
        UUID p = participant(true, -1);
        String base = "/v1/participants/" + p;
        assertThat(postJson(base + "/offboardings", a(), reasonBody()).json().get("result").asString()).isEqualTo("STOPPED");
        try {
            // a Saturday: expiry is Thursday 00:00 Europe/Brussels (UTC+1 in March)
            Reply set = management("PUT", "/test/clock", "{\"instant\":\"2026-03-07T14:00:00Z\"}");
            assertThat(set.status()).isEqualTo(200);
            assertThat(Instant.parse(set.json().get("instant").asString())).isBetween(Instant.parse("2026-03-07T14:00:00Z"), Instant.parse("2026-03-07T14:01:00Z"));
            Reply created = postJson(base + "/forcedOffboardingRequests", a(), reasonBody());
            assertThat(created.status()).isEqualTo(201);
            assertThat(created.json().get("expiresAt").asString()).isEqualTo("2026-03-11T23:00:00Z");
            assertThat(created.json().get("requestedAt").asString()).startsWith("2026-03-07T14:0");

            // jump past the expiry: the request reads as EXPIRED and can not be confirmed
            assertThat(management("PUT", "/test/clock", "{\"instant\":\"2026-03-12T00:00:01Z\"}").status()).isEqualTo(200);
            Reply listed = send("GET", base + "/forcedOffboardingRequests?states=EXPIRED", a(), null, null);
            assertThat(listed.json().get("items")).hasSize(1);
            String requestId = created.json().get("id").asString();
            assertThat(postJson(base + "/forcedOffboardingRequests/" + requestId + "/confirmation", b(), null).status()).isEqualTo(409);

            assertThat(management("PUT", "/test/clock", "{\"instant\":\"nope\"}").status()).isEqualTo(400);
            assertThat(management("PUT", "/test/clock", "{}").status()).isEqualTo(400);
        } finally {
            assertThat(management("DELETE", "/test/clock", null).status()).isEqualTo(204);
        }
    }

    @Test
    void managementEndpoints() {
        assertThat(management("GET", "/health", null).status()).isEqualTo(200);
        assertThat(management("GET", "/metrics", null).status()).isEqualTo(200);
        assertThat(management("GET", "/metrics", null).body()).contains("http_server_requests");
    }

    @Test
    void healthIsNotOnTheApiPort() {
        assertThat(send("GET", "/health", null, null, null).status()).isEqualTo(401);
    }
}
