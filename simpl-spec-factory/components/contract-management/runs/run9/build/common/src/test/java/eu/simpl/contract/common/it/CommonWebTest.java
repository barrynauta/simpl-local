package eu.simpl.contract.common.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(
        classes = CommonTestApp.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration",
            "management.endpoint.health.show-details=never",
            "spring.servlet.multipart.max-file-size=1MB",
            "spring.servlet.multipart.max-request-size=1MB",
            "spring.mvc.problemdetails.enabled=false",
            "logging.structured.format.console=ecs"
        })
class CommonWebTest {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @LocalServerPort
    int port;

    private HttpResponse<String> send(HttpRequest.Builder builder) throws Exception {
        return HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder req(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private HttpRequest.Builder key(String path) {
        return req(path).header("X-Api-Key", "key-connector");
    }

    private static HttpRequest.BodyPublisher json(String body) {
        return HttpRequest.BodyPublishers.ofString(body);
    }

    @Test
    void healthIsOpenAndOtherMethodsAre405() throws Exception {
        assertThat(send(req("/health")).statusCode()).isEqualTo(200);
        HttpResponse<String> base = send(req("/svc/v1/health"));
        assertThat(base.statusCode()).isEqualTo(200);
        assertThat(base.body()).contains("UP").doesNotContain("components");
        HttpResponse<String> post = send(req("/health").POST(json("{}")));
        assertThat(post.statusCode()).isEqualTo(405);
        assertThat(post.headers().firstValue("Allow")).contains("GET");
    }

    @Test
    void missingOrWrongCredentialsAre401BeforeAnythingElse() throws Exception {
        HttpResponse<String> none = send(req("/svc/v1/nothing"));
        assertThat(none.statusCode()).isEqualTo(401);
        assertThat(none.headers().firstValue("Content-Type"))
                .hasValueSatisfying(v -> assertThat(v).startsWith("application/problem+json"));
        assertThat(none.body()).contains("urn:problem-type:simpl:unauthorized").contains("correlationId");
        assertThat(send(req("/svc/v1/echo").header("X-Api-Key", "wrong")).statusCode())
                .isEqualTo(401);
        assertThat(send(req("/svc/v1/read").header("Authorization", "Bearer bad"))
                        .statusCode())
                .isEqualTo(401);
        assertThat(send(req("/svc/v1/read").header("Authorization", "Basic abc"))
                        .statusCode())
                .isEqualTo(401);
    }

    @Test
    void scopeAndRolesGive403AndWrongTypeGives401() throws Exception {
        assertThat(send(req("/svc/v1/echo").header("X-Api-Key", "key-plain").POST(json("{}")))
                        .statusCode())
                .isEqualTo(403);
        // a credential of the wrong type is no credential for the operation (D26): 401
        assertThat(send(req("/svc/v1/read").header("X-Api-Key", "key-connector"))
                        .statusCode())
                .isEqualTo(401);
        assertThat(send(req("/svc/v1/read").header("Authorization", "Bearer norole"))
                        .statusCode())
                .isEqualTo(403);
        assertThat(send(req("/svc/v1/read").header("Authorization", "Bearer reader"))
                        .statusCode())
                .isEqualTo(200);
        assertThat(send(req("/svc/v1/read").header("Authorization", "bearer writer"))
                        .statusCode())
                .isEqualTo(200);
        assertThat(send(req("/svc/v1/write")
                                .header("Authorization", "Bearer reader")
                                .header("Content-Type", "application/json")
                                .POST(json("{}")))
                        .statusCode())
                .isEqualTo(403);
        assertThat(send(req("/svc/v1/write")
                                .header("Authorization", "Bearer writer")
                                .header("Content-Type", "application/json")
                                .POST(json("{}")))
                        .statusCode())
                .isEqualTo(200);
        assertThat(send(req("/svc/v1/things/x").header("Authorization", "Bearer writer"))
                        .statusCode())
                .isEqualTo(401);
    }

    @Test
    void unknownPathIs404AndUndeclaredMethodIs405WithAllow() throws Exception {
        HttpResponse<String> missing = send(key("/svc/v1/unknown"));
        assertThat(missing.statusCode()).isEqualTo(404);
        assertThat(missing.body()).contains("urn:problem-type:simpl:notFound");
        HttpResponse<String> method = send(key("/svc/v1/echo").DELETE());
        assertThat(method.statusCode()).isEqualTo(405);
        assertThat(method.headers().firstValue("Allow")).contains("POST");
        assertThat(send(key("/svc/v1/things/x").PUT(json("{}"))).statusCode()).isEqualTo(405);
    }

    @Test
    void mostSpecificTemplateWins() throws Exception {
        assertThat(send(key("/svc/v1/things/special")).body()).contains("special");
        assertThat(send(key("/svc/v1/things/abc")).body()).contains("abc");
        assertThat(send(key("/svc/v1/things/missing")).statusCode()).isEqualTo(404);
    }

    @Test
    void acceptContentTypeAndSizeChecks() throws Exception {
        assertThat(send(key("/svc/v1/things/a").header("Accept", "application/xml"))
                        .statusCode())
                .isEqualTo(406);
        assertThat(send(key("/svc/v1/things/a").header("Accept", "not a type")).statusCode())
                .isEqualTo(406);
        assertThat(send(key("/svc/v1/things/a").header("Accept", "application/json;q=0"))
                        .statusCode())
                .isEqualTo(406);
        assertThat(send(key("/svc/v1/things/a").header("Accept", "*/*")).statusCode())
                .isEqualTo(200);
        assertThat(send(key("/svc/v1/text").header("Accept", "text/plain")).body())
                .isEqualTo("plain");
        assertThat(send(key("/svc/v1/echo").POST(json("{}"))).statusCode()).isEqualTo(415);
        assertThat(send(key("/svc/v1/echo").header("Content-Type", "text/plain").POST(json("{}")))
                        .statusCode())
                .isEqualTo(415);
        assertThat(send(key("/svc/v1/echo").header("Content-Type", "bad type").POST(json("{}")))
                        .statusCode())
                .isEqualTo(415);
        String big = "{\"a\":\"" + "x".repeat(2 * 1024 * 1024 + 10) + "\"}";
        assertThat(send(key("/svc/v1/echo")
                                .header("Content-Type", "application/json")
                                .POST(json(big)))
                        .statusCode())
                .isEqualTo(413);
        byte[] bigBytes = big.getBytes(StandardCharsets.UTF_8);
        HttpResponse<String> chunked = send(key("/svc/v1/echo")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(bigBytes))));
        assertThat(chunked.statusCode()).isEqualTo(413);
        HttpResponse<String> small = send(key("/svc/v1/echo")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofInputStream(
                        () -> new ByteArrayInputStream("{\"a\":1}".getBytes(StandardCharsets.UTF_8)))));
        assertThat(small.statusCode()).isEqualTo(200);
        assertThat(small.body()).contains("\"a\":1");
    }

    @Test
    void malformedJsonAndParametersAre400() throws Exception {
        HttpResponse<String> bad = send(
                key("/svc/v1/echo").header("Content-Type", "application/json").POST(json("{bad")));
        assertThat(bad.statusCode()).isEqualTo(400);
        assertThat(bad.body()).contains("errors");
        assertThat(send(key("/svc/v1/query?n=abc")).statusCode()).isEqualTo(400);
        assertThat(send(key("/svc/v1/query")).statusCode()).isEqualTo(400);
        assertThat(send(key("/svc/v1/query?n=3")).body()).contains("3");
        assertThat(send(key("/svc/v1/query?=false")).statusCode()).isEqualTo(400);
    }

    @Test
    void multipartChecks() throws Exception {
        String boundary = "BOUNDARY123";
        String ok = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.txt\"\r\n"
                + "Content-Type: text/plain\r\n\r\nhello\r\n--" + boundary + "--\r\n";
        assertThat(send(key("/svc/v1/upload")
                                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                                .POST(json(ok)))
                        .body())
                .contains("\"size\":5");
        String other = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"other\"\r\n\r\nhello\r\n--"
                + boundary + "--\r\n";
        assertThat(send(key("/svc/v1/upload")
                                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                                .POST(json(other)))
                        .statusCode())
                .isEqualTo(400);
        assertThat(send(key("/svc/v1/upload")
                                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                                .POST(json("garbage")))
                        .statusCode())
                .isEqualTo(400);
        assertThat(send(key("/svc/v1/upload")
                                .header("Content-Type", "application/json")
                                .POST(json("{}")))
                        .statusCode())
                .isEqualTo(415);
        String tooBig = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.txt\"\r\n"
                + "Content-Type: text/plain\r\n\r\n" + "y".repeat(1024 * 1024 + 100) + "\r\n--" + boundary + "--\r\n";
        assertThat(send(key("/svc/v1/upload")
                                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                                .POST(json(tooBig)))
                        .statusCode())
                .isEqualTo(413);
    }

    @Test
    void failuresBecomeProblemsWithoutInternalDetail() throws Exception {
        HttpResponse<String> store = send(key("/svc/v1/boom/store"));
        assertThat(store.statusCode()).isEqualTo(500);
        assertThat(store.body()).contains("Quote the correlationId").doesNotContain("db-host");
        HttpResponse<String> other = send(key("/svc/v1/boom/other"));
        assertThat(other.statusCode()).isEqualTo(500);
        assertThat(other.body()).doesNotContain("secret");
        assertThat(send(key("/svc/v1/boom/conflict")).statusCode()).isEqualTo(409);
        assertThat(send(key("/svc/v1/boom/forbidden")).statusCode()).isEqualTo(403);
        assertThat(send(key("/svc/v1/boom/server")).body()).contains("Neighbour unavailable");
    }

    @Test
    void correlationIdIsEchoedWhenValidAndReplacedWhenNot() throws Exception {
        HttpResponse<String> valid = send(key("/svc/v1/things/a").header("X-Correlation-Id", "abc-123"));
        assertThat(valid.headers().firstValue("X-Correlation-Id")).contains("abc-123");
        assertThat(valid.headers().firstValue("X-Content-Type-Options")).contains("nosniff");
        HttpResponse<String> invalid = send(key("/svc/v1/things/a").header("X-Correlation-Id", "bad id!"));
        assertThat(invalid.headers().firstValue("X-Correlation-Id"))
                .hasValueSatisfying(v -> assertThat(v).isNotEqualTo("bad id!").matches("[A-Za-z0-9-]{1,64}"));
        HttpResponse<String> problem = send(req("/svc/v1/things/a").header("X-Correlation-Id", "corr-1"));
        assertThat(problem.body()).contains("\"correlationId\":\"corr-1\"");
    }
}
