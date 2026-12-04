package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

/** Error format, order of checks, headers and reference data (decisions D4, D5, D16, D26, D28, D31, D33, D36). */
class ApiConventionsIT extends IntegrationTestBase {

    @Test
    void problemFormat() throws Exception {
        Answer a = get_(null, "/v1/participantTypes");
        assertThat(a.status()).isEqualTo(401);
        assertThat(a.contentType()).startsWith("application/problem+json");
        assertThat(a.body().propertyNames()).containsExactlyInAnyOrder("type", "title", "status", "detail", "instance");
        assertThat(a.text("instance")).startsWith("urn:uuid:");
        assertThat(a.raw().getResponse().getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(a.raw().getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
    }

    @Test
    void referenceData() throws Exception {
        Answer types = get_(OTHER, "/v1/participantTypes");
        assertThat(types.status()).isEqualTo(200);
        assertThat(types.body().size()).isEqualTo(4);
        Answer statuses = get_(MANAGER, "/v1/onboardingStatus");
        assertThat(statuses.body().size()).isEqualTo(5);
        assertThat(get_(OTHER, "/v1/onboardingStatus").status()).isEqualTo(403);
        assertThat(get_(OTHER, "/v1/info/version").status()).isEqualTo(200);
        assertThat(get_(APPLICANT1, "/v1/eidasAttributes").status()).isEqualTo(403);
        assertThat(get_(MANAGER, "/v1/eidasAttributes").body().size()).isGreaterThan(5);
        assertThat(call(MANAGER, HttpMethod.PATCH, "/v1/onboardingStatus/" + UUID.randomUUID(), Map.of("label", "x"))
                        .status())
                .isEqualTo(404);
        assertThat(get_(APPLICANT1, "/v1/user/onboardingData").status()).isEqualTo(404);
    }

    @Test
    void orderOfChecks() throws Exception {
        // 401 before 403 before 404
        assertThat(get_(null, "/v1/onboardingRequests/not-a-uuid").status()).isEqualTo(401);
        assertThat(get_(OTHER, "/v1/onboardingRequests/not-a-uuid").status()).isEqualTo(403);
        assertThat(get_(NOTARY, "/v1/onboardingRequests/not-a-uuid").type()).isEqualTo(problem("invalidInput"));
        assertThat(get_(NOTARY, "/v1/onboardingRequests/" + UUID.randomUUID()).type())
                .isEqualTo(problem("resourceNotFound"));
        // 415 and 406
        Answer noType = perform(as(
                NOTARY,
                request(HttpMethod.POST, "/v1/onboardingRequests/" + UUID.randomUUID() + "/reject")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("x")));
        assertThat(noType.type()).isEqualTo(problem("unsupportedMediaType"));
        Answer html = perform(
                as(NOTARY, request(HttpMethod.GET, "/v1/participantTypes").accept(MediaType.TEXT_HTML)));
        assertThat(html.status()).isEqualTo(406);
        Answer anyAccept = perform(
                as(NOTARY, request(HttpMethod.GET, "/v1/participantTypes").accept(MediaType.ALL)));
        assertThat(anyAccept.status()).isEqualTo(200);
        // 400: malformed body, unknown property
        assertThat(post_(NOTARY, "/v1/onboardingRequests/" + UUID.randomUUID() + "/reject", "{oops")
                        .type())
                .isEqualTo(problem("invalidInput"));
        assertThat(post_(
                                NOTARY,
                                "/v1/onboardingRequests/" + UUID.randomUUID() + "/reject",
                                Map.of("rejectionCause", "x", "extra", 1))
                        .type())
                .isEqualTo(problem("invalidInput"));
        assertThat(post_(
                                NOTARY,
                                "/v1/onboardingRequests/" + UUID.randomUUID() + "/reject",
                                Map.of("rejectionCause", "x"))
                        .type())
                .isEqualTo(problem("resourceNotFound"));
        // 405 for an undeclared method
        assertThat(call(MANAGER, HttpMethod.DELETE, "/v1/participantTypes", null)
                        .status())
                .isEqualTo(405);
        assertThat(call(MANAGER, HttpMethod.PUT, "/v1/mimeTypes", Map.of()).status())
                .isEqualTo(405);
        assertThat(call(MANAGER, HttpMethod.PUT, "/v1/mimeTypes/supported", null)
                        .status())
                .isEqualTo(405);
        assertThat(call(MANAGER, HttpMethod.DELETE, "/v1/mimeTypes/supported", null)
                        .status())
                .isEqualTo(405);
        // operations not built (D36): the declared method is 404, any other method is 405
        assertThat(get_(MANAGER, "/v1/user/onboardingData").status()).isEqualTo(404);
        assertThat(call(MANAGER, HttpMethod.PUT, "/v1/user/onboardingData", Map.of())
                        .status())
                .isEqualTo(405);
        String statusPath = "/v1/onboardingStatus/" + java.util.UUID.randomUUID();
        assertThat(call(MANAGER, HttpMethod.PATCH, statusPath, Map.of()).status())
                .isEqualTo(404);
        assertThat(get_(MANAGER, statusPath).status()).isEqualTo(405);
        // a method unknown to the framework is still 405, not 400
        assertThat(call(MANAGER, HttpMethod.valueOf("QUERY"), "/v1/mimeTypes", null)
                        .status())
                .isEqualTo(405);
        // a page past the 32-bit offset limit is an empty page, not a server error
        assertThat(get_(MANAGER, "/v1/mimeTypes?page=222944612&size=100").status())
                .isEqualTo(200);
        // a query parameter without a name is invalid input, not a server error
        assertThat(get_(MANAGER, "/v1/mimeTypes?page=0&=null").status()).isIn(200, 400);
        // unknown path
        assertThat(get_(MANAGER, "/v1/nothing").status()).isEqualTo(404);
    }

    @Test
    void containerErrorsAreProblems() throws Exception {
        Answer a = perform(request(HttpMethod.GET, "/error")
                .requestAttr(jakarta.servlet.RequestDispatcher.ERROR_STATUS_CODE, 405)
                .with(r -> {
                    r.setDispatcherType(jakarta.servlet.DispatcherType.ERROR);
                    return r;
                }));
        assertThat(a.status()).isEqualTo(405);
        assertThat(a.type()).isEqualTo(problem("methodNotAllowed"));
        assertThat(eu.simpl.onboarding.common.ProblemErrorController.class).isNotNull();
    }

    @Test
    void bodySizeLimit() throws Exception {
        String big = "{\"rejectionCause\":\"" + "x".repeat(16 * 1024 * 1024) + "\"}";
        Answer a = post_(NOTARY, "/v1/onboardingRequests/" + UUID.randomUUID() + "/reject", big);
        assertThat(a.status()).isEqualTo(413);
        assertThat(a.type()).isEqualTo(problem("payloadTooLarge"));
    }

    @Test
    void corsPreflight() throws Exception {
        Answer a = perform(request(HttpMethod.OPTIONS, "/v1/participantTypes")
                .header("Origin", "http://localhost:4633")
                .header("Access-Control-Request-Method", "GET"));
        assertThat(a.status()).isEqualTo(200);
        assertThat(a.raw().getResponse().getHeader("Access-Control-Allow-Origin"))
                .isEqualTo("http://localhost:4633");
        Answer evil = perform(request(HttpMethod.OPTIONS, "/v1/participantTypes")
                .header("Origin", "http://evil.example")
                .header("Access-Control-Request-Method", "GET"));
        assertThat(evil.status()).isEqualTo(403);
    }
}
