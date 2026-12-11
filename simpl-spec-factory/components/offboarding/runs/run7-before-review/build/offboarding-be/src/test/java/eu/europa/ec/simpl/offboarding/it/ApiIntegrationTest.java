package eu.europa.ec.simpl.offboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

import eu.europa.ec.simpl.offboarding.jobs.Jobs;
import eu.europa.ec.simpl.offboarding.support.IntegrationTest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

class ApiIntegrationTest extends IntegrationTest {
    private static final String REASON = "{\"reason\":\"The participant left the data space for good.\"}";

    @Autowired
    Jobs jobs;

    private static String base(UUID id) {
        return "/v1/participants/" + id;
    }

    private static void assertProblem(HttpResponse<String> r, int status, String code) {
        assertThat(r.statusCode()).as(r.body()).isEqualTo(status);
        assertThat(r.headers().firstValue("Content-Type"))
                .hasValueSatisfying(v -> assertThat(v).startsWith("application/problem+json"));
        JsonNode body = json(r.body());
        List<String> names = new ArrayList<>();
        body.propertyNames().forEach(names::add);
        assertThat(names).containsExactly("type", "title", "status", "detail", "instance");
        assertThat(body.get("type").asString()).isEqualTo("urn:problem-type:simpl:offboarding:" + code);
        assertThat(body.get("status").asInt()).isEqualTo(status);
    }

    @Test
    void completesAnOffboardingAndRelaysTheEmail() {
        UUID id = UUID.randomUUID();
        participant(id, "ACTIVE", "[\"PROVIDER\"]", "[]", "rep@example.org");
        WM.stubFor(get(urlPathEqualTo("/onb/participants/" + id + "/tier1Users"))
                .willReturn(okJson("{\"userIds\":[\"u1-" + id + "\",\"u2-" + id + "\"]}")));
        WM.stubFor(get(urlPathEqualTo("/ur/users/u1-" + id))
                .willReturn(okJson("{\"id\":\"u1\",\"username\":\"one\",\"enabled\":true,\"extra\":1}")));
        WM.stubFor(
                get(urlPathEqualTo("/ur/users/u2-" + id)).willReturn(aResponse().withStatus(404)));
        WM.stubFor(
                put(urlPathEqualTo("/ur/users/u1-" + id)).willReturn(aResponse().withStatus(200)));

        HttpResponse<String> r = operator("op-a", "POST", base(id) + "/offboardings", REASON);
        assertThat(r.statusCode()).as(r.body()).isEqualTo(201);
        JsonNode record = json(r.body());
        assertThat(record.get("result").asString()).isEqualTo("COMPLETED");
        assertThat(record.get("notification").asString()).isEqualTo("QUEUED");
        assertThat(record.get("disabledUserIds").get(0).asString()).isEqualTo("u1-" + id);
        assertThat(record.get("participant").get("status").asString()).isEqualTo("OFFBOARDED");
        assertThat(r.headers().firstValue("Location"))
                .hasValue("/v1/participants/" + id + "/offboardings/"
                        + record.get("id").asString());
        // REG-001: the answer holds microsecond values, the same ones the store gives back
        Instant requestedAt = Instant.parse(record.get("requestedAt").asString());
        assertThat(requestedAt.getNano() % 1000).isZero();

        HttpResponse<String> read = operator(
                "op-a", "GET", base(id) + "/offboardings/" + record.get("id").asString(), null);
        assertThat(read.statusCode()).isEqualTo(200);
        JsonNode stored = json(read.body());
        assertThat(Instant.parse(stored.get("requestedAt").asString())).isEqualTo(requestedAt);
        assertThat(Instant.parse(stored.get("finishedAt").asString()))
                .isEqualTo(Instant.parse(record.get("finishedAt").asString()));

        jobs.relay();
        verify(kafka, atLeastOnce()).send(any(ProducerRecord.class));
        JsonNode after = json(operator(
                        "op-a",
                        "GET",
                        base(id) + "/offboardings/" + record.get("id").asString(),
                        null)
                .body());
        assertThat(after.get("notification").asString()).isEqualTo("SENT");
    }

    @Test
    void stoppedAttemptCanBeForcedBySecondOperator() {
        UUID id = UUID.randomUUID();
        participant(
                id,
                "ACTIVE",
                "[\"CONSUMER\"]",
                "[{\"tier2Fqdn\":\"a1.agents.invalid\",\"credentialId\":\"z1\",\"credentialStatus\":\"VALID\"}]",
                null);
        HttpResponse<String> stopped = operator("op-a", "POST", base(id) + "/offboardings", REASON);
        assertThat(stopped.statusCode()).as(stopped.body()).isEqualTo(201);
        JsonNode attempt = json(stopped.body());
        assertThat(attempt.get("result").asString()).isEqualTo("STOPPED");
        assertThat(attempt.get("checks").get(0).get("outcome").asString()).isEqualTo("NOT_POSSIBLE");

        HttpResponse<String> created = operator("op-a", "POST", base(id) + "/forcedOffboardingRequests", REASON);
        assertThat(created.statusCode()).as(created.body()).isEqualTo(201);
        JsonNode request = json(created.body());
        assertThat(request.get("state").asString()).isEqualTo("PENDING");
        assertThat(request.get("basedOnOffboardingId").asString())
                .isEqualTo(attempt.get("id").asString());
        String requestPath =
                base(id) + "/forcedOffboardingRequests/" + request.get("id").asString();

        assertProblem(operator("op-a", "POST", base(id) + "/forcedOffboardingRequests", REASON), 409, "resourceInUse");
        HttpResponse<String> list = operator("op-a", "GET", base(id) + "/forcedOffboardingRequests", null);
        assertThat(json(list.body()).get("items").size()).isEqualTo(1);
        HttpResponse<String> none =
                operator("op-a", "GET", base(id) + "/forcedOffboardingRequests?states=CANCELLED", null);
        assertThat(json(none.body()).get("items").size()).isZero();

        assertProblem(operator("op-a", "POST", requestPath + "/confirmation", null), 409, "sameOperator");
        HttpResponse<String> forced = operator("op-b", "POST", requestPath + "/confirmation", null);
        assertThat(forced.statusCode()).as(forced.body()).isEqualTo(201);
        JsonNode record = json(forced.body());
        assertThat(record.get("result").asString()).isEqualTo("FORCED");
        assertThat(record.get("forcedRequest").get("confirmedBy").asString()).isEqualTo("op-b");
        assertThat(record.get("notification").asString()).isEqualTo("NO_ADDRESS");
        assertProblem(operator("op-b", "POST", requestPath + "/cancellation", null), 409, "invalidState");
    }

    @Test
    void forcedRequestCanBeCancelled() {
        UUID id = UUID.randomUUID();
        participant(
                id,
                "ACTIVE",
                "[]",
                "[{\"tier2Fqdn\":\"b1.agents.invalid\",\"credentialId\":\"z1\",\"credentialStatus\":\"VALID\"}]",
                null);
        assertProblem(operator("op-a", "POST", base(id) + "/forcedOffboardingRequests", REASON), 409, "invalidState");
        operator("op-a", "POST", base(id) + "/offboardings", REASON);
        JsonNode request = json(operator("op-a", "POST", base(id) + "/forcedOffboardingRequests", REASON)
                .body());
        String path =
                base(id) + "/forcedOffboardingRequests/" + request.get("id").asString();
        HttpResponse<String> cancelled = operator("op-b", "POST", path + "/cancellation", null);
        assertThat(cancelled.statusCode()).isEqualTo(200);
        assertThat(json(cancelled.body()).get("state").asString()).isEqualTo("CANCELLED");
        assertProblem(operator("op-b", "POST", path + "/cancellation", null), 409, "invalidState");
        assertProblem(operator("op-b", "POST", path + "/confirmation", null), 409, "invalidState");
        assertProblem(
                operator(
                        "op-b",
                        "POST",
                        base(id) + "/forcedOffboardingRequests/" + UUID.randomUUID() + "/cancellation",
                        null),
                404,
                "resourceNotFound");
        jobs.expire();
        jobs.purge();
        jobs.recover();
    }

    @Test
    void refusesInTheDecidedOrder() {
        UUID id = UUID.randomUUID();
        participant(id, "ACTIVE", "[]", "[]", null);
        assertProblem(call("GET", "/nowhere", null), 401, "authenticationRequired");
        assertProblem(
                call("POST", base(id) + "/offboardings", REASON, "Authorization", "Bearer bad"),
                401,
                "authenticationRequired");
        assertProblem(
                call("GET", "/nowhere", null, "Authorization", "Bearer " + token("op", false)), 403, "accessDenied");
        assertProblem(operator("op", "GET", "/v1/nowhere", null), 404, "resourceNotFound");
        HttpResponse<String> method = operator("op", "DELETE", base(id) + "/forcedOffboardingRequests", null);
        assertProblem(method, 405, "methodNotAllowed");
        assertThat(method.headers().firstValue("Allow")).hasValue("GET, POST");
        String auth = "Bearer " + token("op", true);
        assertProblem(
                call("POST", base(id) + "/offboardings", REASON, "Authorization", auth, "Content-Type", "text/plain"),
                415,
                "unsupportedMediaType");
        String big = "{\"reason\":\"" + "x".repeat(20000) + "\"}";
        assertProblem(
                call(
                        "POST",
                        base(id) + "/offboardings",
                        big,
                        "Authorization",
                        auth,
                        "Content-Type",
                        "application/json"),
                413,
                "payloadTooLarge");
        assertProblem(
                call(
                        "GET",
                        base(id) + "/forcedOffboardingRequests",
                        null,
                        "Authorization",
                        auth,
                        "Accept",
                        "text/html"),
                406,
                "notAcceptable");
        assertProblem(
                operator("op", "GET", "/v1/participants/not-a-uuid/forcedOffboardingRequests", null),
                400,
                "invalidInput");
        assertProblem(
                operator("op", "POST", base(id) + "/offboardings", "{\"reason\":\"short\"}"), 400, "invalidInput");
        assertProblem(
                operator("op", "GET", base(id) + "/forcedOffboardingRequests?states=NOPE", null), 400, "invalidInput");
        assertProblem(
                operator("op", "GET", base(id) + "/forcedOffboardingRequests?a=%C3%28", null), 400, "invalidInput");
        assertProblem(
                operator("op", "GET", base(id) + "/offboardings/" + UUID.randomUUID(), null), 404, "resourceNotFound");
        assertProblem(operator("op", "GET", base(id) + "/x;y/offboardings", null), 400, "invalidInput");
    }

    @Test
    void multipartContentTypeOnGetIsNeverAServerError() {
        UUID id = UUID.randomUUID();
        participant(id, "ACTIVE", "[]", "[]", null);
        HttpResponse<String> r = call(
                "GET",
                base(id) + "/forcedOffboardingRequests?states=PENDING",
                null,
                "Authorization",
                "Bearer " + token("op", true),
                "Content-Type",
                "multipart/form-data");
        assertThat(r.statusCode()).as(r.body()).isIn(200, 400);
        if (r.statusCode() == 400) {
            assertProblem(r, 400, "invalidInput");
        }
    }

    @Test
    void neighbourFailuresMapToProblems() {
        UUID missing = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + missing))
                .willReturn(aResponse().withStatus(404)));
        assertProblem(operator("op", "POST", base(missing) + "/offboardings", REASON), 404, "resourceNotFound");
        UUID down = UUID.randomUUID();
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + down))
                .willReturn(aResponse().withStatus(503)));
        assertProblem(operator("op", "POST", base(down) + "/offboardings", REASON), 503, "dependencyUnavailable");
        UUID gone = UUID.randomUUID();
        participant(gone, "OFFBOARDED", "[]", "[]", null);
        assertProblem(operator("op", "POST", base(gone) + "/offboardings", REASON), 409, "invalidState");
        UUID stuck = UUID.randomUUID();
        participant(stuck, "ACTIVE", "[]", "[]", null);
        WM.stubFor(put(urlPathEqualTo("/idp/participants/" + stuck + "/status"))
                .willReturn(aResponse().withStatus(500)));
        status(stuck, "ACTIVE");
        assertProblem(operator("op", "POST", base(stuck) + "/offboardings", REASON), 503, "dependencyUnavailable");
    }

    @Test
    void openapiAndManagementPort() {
        HttpResponse<String> api = call("GET", "/v1/openapi.yaml", null);
        assertThat(api.statusCode()).isEqualTo(200);
        assertThat(api.body()).contains("openapi");
        assertThat(callOn(MANAGEMENT_PORT, "GET", "/health", null).statusCode()).isEqualTo(200);
        assertProblem(callOn(MANAGEMENT_PORT, "GET", "/v1/openapi.yaml", null), 404, "resourceNotFound");
        HttpResponse<String> set = callOn(
                MANAGEMENT_PORT,
                "PUT",
                "/test/clock",
                "{\"instant\":\"2030-01-01T00:00:00Z\"}",
                "Content-Type",
                "application/json");
        assertThat(set.statusCode()).as(set.body()).isEqualTo(200);
        assertThat(set.body()).contains("2030-01-01");
        assertProblem(
                callOn(
                        MANAGEMENT_PORT,
                        "PUT",
                        "/test/clock",
                        "{\"instant\":\"later\"}",
                        "Content-Type",
                        "application/json"),
                400,
                "invalidInput");
        assertThat(callOn(MANAGEMENT_PORT, "DELETE", "/test/clock", null).statusCode())
                .isEqualTo(204);
    }
}
