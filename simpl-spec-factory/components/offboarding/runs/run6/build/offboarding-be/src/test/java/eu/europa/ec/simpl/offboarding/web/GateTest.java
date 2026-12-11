package eu.europa.ec.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class GateTest {
    static final String P = "/v1/participants/26fa5d4f-ff89-490d-ba3e-fac0a33cb26f";
    final ProblemWriter writer = new ProblemWriter(mock(CallLog.class));
    final ApiGateFilter gate = new ApiGateFilter(writer, 16384, 8081);

    MockHttpServletResponse run(MockHttpServletRequest req) throws Exception {
        MockHttpServletResponse res = new MockHttpServletResponse();
        req.setLocalPort(8080);
        gate.doFilter(req, res, new MockFilterChain());
        return res;
    }

    MockHttpServletRequest post(String path, String contentType, String body) {
        MockHttpServletRequest r = new MockHttpServletRequest("POST", path);
        if (contentType != null) {
            r.setContentType(contentType);
        }
        if (body != null) {
            r.setContent(body.getBytes(StandardCharsets.UTF_8));
        }
        return r;
    }

    String type(MockHttpServletResponse r) throws Exception {
        String s = r.getContentAsString();
        int i = s.indexOf("urn:problem-type:simpl:offboarding:");
        return i < 0 ? "" : s.substring(i + 35, s.indexOf('"', i));
    }

    @Test
    void unknownPathIs404AndUndeclaredMethodIs405WithAllow() throws Exception {
        assertThat(run(new MockHttpServletRequest("GET", "/v1/nothing")).getStatus())
                .isEqualTo(404);
        MockHttpServletResponse r = run(new MockHttpServletRequest("DELETE", P + "/offboardings"));
        assertThat(r.getStatus()).isEqualTo(405);
        assertThat(r.getHeader("Allow")).isEqualTo("POST");
        assertThat(r.getContentType()).isEqualTo("application/problem+json");
        assertThat(type(r)).isEqualTo("methodNotAllowed");
        assertThat(run(new MockHttpServletRequest("TRACE", P + "/forcedOffboardingRequests"))
                        .getHeader("Allow"))
                .isEqualTo("GET, POST");
        assertThat(run(new MockHttpServletRequest("QUERY", "/v1/participants/x/offboardings/y"))
                        .getStatus())
                .isEqualTo(405);
    }

    @Test
    void notAcceptableBeforeBodyChecks() throws Exception {
        MockHttpServletRequest r = post(P + "/offboardings", "text/plain", "x");
        r.addHeader("Accept", "text/html");
        assertThat(run(r).getStatus()).isEqualTo(406);
        MockHttpServletRequest ok =
                post(P + "/offboardings", "application/json", "{\"reason\":\"" + "a".repeat(25) + "\"}");
        ok.addHeader("Accept", "application/problem+json");
        assertThat(run(ok).getStatus()).isEqualTo(200);
        MockHttpServletRequest star = new MockHttpServletRequest("GET", P + "/forcedOffboardingRequests");
        star.addHeader("Accept", "*/*");
        assertThat(run(star).getStatus()).isEqualTo(200);
    }

    @Test
    void mediaTypeBeforeSizeBeforeValidation() throws Exception { // D120, D153
        assertThat(run(post(P + "/offboardings", "text/plain", "{}")).getStatus())
                .isEqualTo(415);
        assertThat(run(post(P + "/offboardings", "application/xml", "<a/>")).getStatus())
                .isEqualTo(415);
        assertThat(run(post(P + "/offboardings", "multipart/form-data", "x")).getStatus())
                .isEqualTo(415);
        assertThat(run(post("/v1/participants/not-a-uuid/offboardings", "text/plain", "x"))
                        .getStatus())
                .isEqualTo(415);
        assertThat(run(post(P + "/offboardings", "application/json", "x".repeat(17000)))
                        .getStatus())
                .isEqualTo(413);
        assertThat(run(post(P + "/offboardings", null, null)).getStatus()).isEqualTo(400);
        assertThat(run(post(P + "/offboardings", "text/plain", null)).getStatus())
                .isEqualTo(400);
        assertThat(run(post("/v1/participants/not-a-uuid/offboardings", "application/json", "{}"))
                        .getStatus())
                .isEqualTo(400);
    }

    @Test
    void reasonRules() throws Exception { // OFFB-3/AC12, OFFB-25/AC2
        String ok = "a".repeat(20);
        assertThat(ApiGateFilter.validateReason("{\"reason\":\"" + ok + "\"}")).isEqualTo(ok);
        for (String bad : new String[] {
            "{}",
            "[]",
            "null",
            "{\"reason\":null}",
            "{\"reason\":1}",
            "{\"reason\":\"short\"}",
            "{\"reason\":\"" + " ".repeat(25) + "\"}",
            "{\"reason\":\"" + "a".repeat(2001) + "\"}",
            "{\"reason\":\"" + ok + "\",\"x\":1}",
            "{\"reason\":\"" + ok + "\",\"reason\":\"" + ok + "\"}",
            "{bad"
        }) {
            assertThat(run(post(P + "/forcedOffboardingRequests", "application/json", bad))
                            .getStatus())
                    .as(bad)
                    .isEqualTo(400);
        }
    }

    @Test
    void pathIdsAndStates() throws Exception { // OFFB-11/AC8, D143
        assertThat(run(new MockHttpServletRequest("GET", P + "/offboardings/123"))
                        .getStatus())
                .isEqualTo(400);
        MockHttpServletRequest bad = new MockHttpServletRequest("GET", P + "/forcedOffboardingRequests");
        bad.setQueryString("states=WRONG");
        assertThat(run(bad).getStatus()).isEqualTo(400);
        MockHttpServletRequest good = new MockHttpServletRequest("GET", P + "/forcedOffboardingRequests");
        good.setQueryString("states=PENDING&states=EXPIRED&other=1");
        assertThat(run(good).getStatus()).isEqualTo(200);
        MockHttpServletRequest flagged = new MockHttpServletRequest("GET", P + "/forcedOffboardingRequests");
        flagged.setAttribute(RequestContext.BAD_QUERY, Boolean.TRUE);
        assertThat(run(flagged).getStatus()).isEqualTo(400);
        assertThat(run(new MockHttpServletRequest(
                                "POST",
                                P + "/forcedOffboardingRequests/0193a700-1111-7a22-8b33-4c4d5e6f7a8b/cancellation"))
                        .getStatus())
                .isEqualTo(200);
    }

    @Test
    void queryStringParsing() {
        assertThat(QueryCheck.valid("states=PENDING&a=b")).isTrue();
        assertThat(QueryCheck.valid("states=%E2%82%AC")).isTrue();
        assertThat(QueryCheck.valid("a=%zz")).isFalse();
        assertThat(QueryCheck.valid("a=%C3")).isFalse();
        assertThat(QueryCheck.valid("=x")).isFalse();
        assertThat(QueryCheck.valid("&&")).isTrue();
    }

    @Test
    void problemTypesAreUrns() {
        for (ProblemType t : ProblemType.values()) {
            assertThat(t.uri()).startsWith("urn:problem-type:simpl:offboarding:");
            Problem p = Problem.of(t, null);
            assertThat(p.instance()).matches("^urn:uuid:[0-9a-f-]{36}$");
            assertThat(p.status()).isEqualTo(t.status());
        }
        assertThat(Problem.of(ProblemType.INVALID_INPUT, "x".repeat(2000)).detail())
                .hasSize(1000);
        assertThat(Routes.operation(Routes.match(P + "/forcedOffboardingRequests"), "GET"))
                .isEqualTo("listForcedOffboardingRequests");
        assertThat(ApiGateFilter.isJson("application/json; charset=utf-8")).isTrue();
        assertThat(ApiGateFilter.isJson("application/json; charset=latin1")).isFalse();
        assertThat(ApiGateFilter.isJson("application/merge-patch+json")).isFalse();
        assertThat(ApiGateFilter.isJson(";;")).isFalse();
    }
}
