package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.core.env.Environment;

/** The checks that every operation shares, and their order (D23, D42). */
@AutoConfigureMetrics
class EveryOperationTest extends BridgeTest {

    @Autowired
    private Environment environment;

    private static final String BIG = "{\"x\":\"" + "x".repeat(1024 * 1024) + "\"}";

    @ParameterizedTest
    @CsvSource({
        "fm1,GET,/domeEnvironments,,",
        "fm1,GET,/discoveryConfiguration,,",
        "fm1,PUT,/discoveryConfiguration,putDiscoveryConfiguration,json",
        "fm1,DELETE,/discoveryConfiguration,deleteDiscoveryConfiguration,",
        "qma1,POST,/searches,,json",
        "qma1,GET,/searchScope,,",
        "fm1,GET,/onboarding,,",
        "fm1,POST,/onboarding,requestOnboarding,json",
        "fm1,POST,/onboarding/correction,prepareOnboardingCorrection,json",
        "fm1,POST,/onboarding/withdrawal,withdrawOnboardingRequest,",
        "fm1,POST,/onboarding/decision,recordOnboardingDecision,json",
        "fm1,PUT,/onboarding/publicationConnection,putPublicationConnection,json",
        "fm1,PATCH,/onboarding/profile,patchOnboardingProfile,merge",
        "fm1,POST,/onboarding/profileDecision,recordProfileDecision,json",
        "fm1,POST,/onboarding/deactivation,deactivateOnboarding,",
        "publisher1,POST,/offerings,publishOffering,json",
        "publisher1,GET,/offerings/svc-1,,",
        "publisher1,PUT,/offerings/svc-1,alignOffering,json",
        "publisher1,DELETE,/offerings/svc-1,withdrawOffering,"
    })
    @DisplayName("DOME-2/AC9 to AC13, D2, D23, D25, D42: 401, 403, 413, 415, 406 in that order, each call audited")
    void sharedChecks(String user, String method, String path, String audited, String body) {
        String other = "publisher1".equals(user) ? "fm1" : "publisher1";
        String[] wrong = {"Content-Type", "text/plain", "Accept", "image/png"};
        String content = body == null ? null : BIG;
        call(null, method, path, content, wrong).isProblem(401, "unauthorized");
        call("norole1", method, path, content, wrong).isProblem(403, "forbidden");
        call(other, method, path, content, wrong).isProblem(403, "forbidden");
        int refused = 3;
        if (body != null) {
            call(user, method, path, BIG, wrong).isProblem(413, "payloadTooLarge");
            call(user, method, path, "[]", wrong).isProblem(415, "unsupportedMediaType");
            String right = "merge".equals(body) ? "application/merge-patch+json" : "application/json";
            call(user, method, path, "[]", "Content-Type", right, "Accept", "image/png")
                    .isProblem(406, "notAcceptable");
            call(user, method, path, "[]").names("body");
            call(user, method, path, "{").names("body");
            refused += 5;
        } else {
            call(user, method, path, null, "Accept", "image/png").isProblem(406, "notAcceptable");
            refused++;
        }
        if (audited == null) {
            assertThat(audit()).isEmpty();
        } else {
            assertThat(audit())
                    .hasSize(refused)
                    .allMatch(e -> e.contains(" " + audited + " ") && e.endsWith("failure"));
            assertThat(audit().getFirst()).startsWith("anonymous ");
        }
    }

    @ParameterizedTest
    @CsvSource({
        "PATCH,/discoveryConfiguration,'GET, PUT, DELETE'",
        "HEAD,/onboarding,'GET, POST'",
        "OPTIONS,/searches,POST",
        "TRACE,/offerings/svc-1,'GET, PUT, DELETE'",
        "QUERY,/domeEnvironments,GET",
        "POST,/openapi.yaml,GET"
    })
    @DisplayName("A method the contract does not have gives 405 with Allow, after the token check")
    void undeclaredMethods(String method, String path, String allowed) throws Exception {
        // TRACE is not possible with HttpClient, so a raw socket sends these requests.
        String answer =
                raw(method + " /domeBridge/v1" + path + " HTTP/1.1", "Authorization: Bearer " + Fakes.token("fm1"));
        assertThat(answer).startsWith("HTTP/1.1 405").containsIgnoringCase("allow: " + allowed);
        assertThat(raw(method + " /domeBridge/v1" + path + " HTTP/1.1", "X-No: token"))
                .startsWith("HTTP/1.1 401");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            GET /domeBridge/v1/unknown HTTP/1.1        | 404 | notFound
            GET /domeBridge/v1/onboarding/ HTTP/1.1    | 404 | notFound
            GET /domeBridge/v1/offerings/a%2Fb HTTP/1.1 | 400 | badRequest
            GET /domeBridge/v1/offerings/a;b HTTP/1.1  | 400 | badRequest
            """, quoteCharacter = '`')
    @DisplayName("AD-10: requests that never reach an operation get a problem too")
    void oddPaths(String line, int status, String type) throws Exception {
        String answer = raw(line, "Authorization: Bearer " + Fakes.token("publisher1"));
        assertThat(answer).startsWith("HTTP/1.1 " + status).contains("domeBridge:" + type);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"a%3Bb", "a;b", "a%2Fb", "a%5Cb", "a%25b", "a%0Db", "a%0Ab", "a%E2%80%A8b", "a%F0%9F%98%80"})
    @DisplayName("D23, D28: odd characters in an identifier are looked at after the token and the role")
    void oddIdentifiers(String id) throws Exception {
        String line = "DELETE /domeBridge/v1/offerings/" + id + " HTTP/1.1";
        assertThat(raw(line, "Authorization: Bearer x")).startsWith("HTTP/1.1 401");
        assertThat(raw(line, "Authorization: Bearer " + Fakes.token("fm1"))).startsWith("HTTP/1.1 403");
        assertThat(raw(line, "Authorization: Bearer " + Fakes.token("publisher1")))
                .startsWith("HTTP/1.1 400")
                .contains("domeBridge:badRequest");
    }

    private String raw(String requestLine, String header) throws java.io.IOException {
        try (var socket = new java.net.Socket("localhost", port)) {
            socket.setSoTimeout(5000);
            socket.getOutputStream()
                    .write((requestLine + "\r\nHost: localhost\r\n" + header + "\r\nConnection: close\r\n\r\n")
                            .getBytes());
            return new String(socket.getInputStream().readAllBytes());
        }
    }

    @Test
    @DisplayName("A content type the server cannot read does no harm to a call without a body")
    void multipartWithoutBoundary() {
        call("fm1", "GET", "/domeEnvironments", null, "Content-Type", "multipart/form-data")
                .is(200);
    }

    @ParameterizedTest
    @ValueSource(strings = {"*/*", "application/*", "application/json;q=0.5, text/html", "text/html, application/json"})
    @DisplayName("D38: Accept headers that allow JSON are served")
    void acceptable(String accept) {
        call("fm1", "GET", "/domeEnvironments", null, "Accept", accept).is(200);
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/json;q=0", "text/html", "not a type"})
    @DisplayName("D38: Accept headers that do not allow JSON give 406")
    void notAcceptable(String accept) {
        call("fm1", "GET", "/domeEnvironments", null, "Accept", accept).isProblem(406, "notAcceptable");
    }

    @Test
    @DisplayName("D42: 406 comes before any work")
    void nothingDone() {
        call("fm1", "PUT", "/discoveryConfiguration", "{\"environment\":\"sandbox\"}", "Accept", "image/png")
                .isProblem(406, "notAcceptable");
        fm("GET", "/discoveryConfiguration", null).is(404);
    }

    @Test
    @DisplayName("D27: a body without a Content-Length is counted too")
    void chunked() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri("/searches"))
                .header("Authorization", "Bearer " + Fakes.token("qma1"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofByteArrays(List.of(BIG.getBytes(), BIG.getBytes())))
                .build();
        HttpResponse<String> answer = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(answer.statusCode()).isEqualTo(413);
    }

    @Test
    @DisplayName("D32, I9: health and metrics need no token; the metrics of DOME exist from the start")
    void management() throws Exception {
        assertThat(manage("/actuator/health/liveness")).contains("UP");
        assertThat(manage("/actuator/health/readiness")).contains("UP");
        assertThat(manage("/actuator/prometheus"))
                .contains("dome_call_errors_total{kind=\"timeout\",operation=\"search\"}")
                .contains("dome_calls_seconds_count{operation=\"create\"}")
                .contains("dome_circuit_state{circuit=\"search\"} 0.0");
        assertThat(manage("/actuator/env")).doesNotContain("propertySources");
    }

    private String manage(String path) throws Exception {
        String managementPort = environment.getProperty("local.management.port");
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + managementPort + path))
                .build();
        return HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString())
                .body();
    }

    @Test
    @DisplayName("API-X: the OpenAPI document of the build is served without a token")
    void contract() {
        Answer answer = call(null, "GET", "/openapi.yaml", null).is(200);
        assertThat(answer.http().body()).startsWith("openapi: 3").contains("operationId: searchDome");
    }
}
