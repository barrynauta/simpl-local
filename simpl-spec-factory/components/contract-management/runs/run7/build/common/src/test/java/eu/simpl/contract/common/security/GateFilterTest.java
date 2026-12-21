package eu.simpl.contract.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.common.testing.Jwts;
import eu.simpl.contract.common.testing.StubServer;
import eu.simpl.contract.common.web.ProblemWriter;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/** The order of checks of D60 and D63, outside any controller. */
class GateFilterTest {
    static StubServer jwks;
    static GateFilter gate;

    @BeforeAll
    static void setUp() {
        jwks = new StubServer().on("GET", "/jwks", 200, Jwts.jwks());
        RouteTable routes = new RouteTable(List.of(
                Route.of("GET", "/health", "health")
                        .produces("application/vnd.spring-boot.actuator.v3+json")
                        .build(),
                Route.of("POST", "/v1/things/{id}", "createThing")
                        .apiKey("connector")
                        .json(true)
                        .build(),
                Route.of("POST", "/v1/things/search", "searchThings")
                        .apiKey("connector")
                        .json(false)
                        .query("page")
                        .build(),
                Route.of("PATCH", "/v1/things/{id}/{op}", "decide").apiKey("ui").build(),
                Route.of("GET", "/v1/things", "listThings")
                        .bearer("CONTRACT_READ", "CONTRACT_WRITE")
                        .query("page")
                        .build(),
                Route.of("POST", "/v1/upload", "upload")
                        .bearer("CONTRACT_WRITE")
                        .multipart(1000)
                        .build()));
        ApiKeys keys = new ApiKeys(Map.of("connector", "key-c", "ui", "key-u", "empty", ""));
        gate = new GateFilter(
                routes,
                keys,
                TokenVerifier.create(jwks.url() + "/jwks", Jwts.ISSUER, Jwts.AUDIENCE),
                new ProblemWriter(new JsonMapper()));
    }

    @AfterAll
    static void tearDown() {
        jwks.close();
    }

    static MockHttpServletResponse run(MockHttpServletRequest rq) throws Exception {
        MockHttpServletResponse rs = new MockHttpServletResponse();
        gate.doFilter(rq, rs, new MockFilterChain());
        return rs;
    }

    static MockHttpServletRequest rq(String method, String path) {
        MockHttpServletRequest r = new MockHttpServletRequest(method, path);
        r.setRequestURI(path);
        return r;
    }

    @Test
    void publicHealthPasses() throws Exception {
        assertThat(run(rq("GET", "/health")).getStatus()).isEqualTo(200);
    }

    @Test
    void noCredentialsGive401EvenOnUnknownPath() throws Exception {
        assertThat(run(rq("GET", "/v1/unknown")).getStatus()).isEqualTo(401);
        MockHttpServletResponse rs = run(rq("POST", "/v1/things/a"));
        assertThat(rs.getStatus()).isEqualTo(401);
        assertThat(rs.getContentType()).startsWith("application/problem+json");
        assertThat(rs.getContentAsString())
                .contains("urn:problem-type:simpl:unauthorized", "Missing or invalid credentials");
    }

    @Test
    void wrongKeyGives401AndEmptyConfiguredKeyNeverMatches() throws Exception {
        MockHttpServletRequest r = rq("POST", "/v1/things/a");
        r.addHeader("X-Api-Key", "nope");
        assertThat(run(r).getStatus()).isEqualTo(401);
        MockHttpServletRequest e = rq("POST", "/v1/things/a");
        e.addHeader("X-Api-Key", "");
        assertThat(run(e).getStatus()).isEqualTo(401);
    }

    @Test
    void unknownPathWithValidKeyGives404() throws Exception {
        MockHttpServletRequest r = rq("GET", "/v1/unknown");
        r.addHeader("X-Api-Key", "key-c");
        assertThat(run(r).getStatus()).isEqualTo(404);
    }

    @Test
    void undeclaredMethodGives405WithAllowForAnyAuthenticatedCaller() throws Exception {
        MockHttpServletRequest r = rq("PUT", "/v1/things/a/update");
        r.addHeader("X-Api-Key", "key-c");
        MockHttpServletResponse rs = run(r);
        assertThat(rs.getStatus()).isEqualTo(405);
        assertThat(rs.getHeader("Allow")).isEqualTo("PATCH");
        assertThat(run(rq("PUT", "/v1/things/a/update")).getStatus()).isEqualTo(401);
    }

    @Test
    void keyOutsideItsOperationsGives403() throws Exception {
        MockHttpServletRequest r = rq("POST", "/v1/things/a");
        r.addHeader("X-Api-Key", "key-u");
        r.setContentType("application/json");
        r.setContent("{}".getBytes());
        assertThat(run(r).getStatus()).isEqualTo(403);
    }

    @Test
    void wrongKindOfCredentialIsAMissingCredential() throws Exception {
        // D26: a token is no API key and an API key is no token, so the credential is missing: 401.
        MockHttpServletRequest r = rq("POST", "/v1/things/a");
        r.addHeader("Authorization", "Bearer " + Jwts.token("u", "CONTRACT_WRITE"));
        assertThat(run(r).getStatus()).isEqualTo(401);
        MockHttpServletRequest k = rq("GET", "/v1/things");
        k.addHeader("X-Api-Key", "key-c");
        assertThat(run(k).getStatus()).isEqualTo(401);
    }

    @Test
    void tokensAreValidatedAndRolesChecked() throws Exception {
        assertThat(bearer(Jwts.token("u", "CONTRACT_READ")).getStatus()).isEqualTo(200);
        assertThat(bearer(Jwts.token("u")).getStatus()).isEqualTo(403);
        assertThat(bearer(Jwts.expired("u", "CONTRACT_READ")).getStatus()).isEqualTo(401);
        assertThat(bearer(Jwts.wrongIssuer("u", "CONTRACT_READ")).getStatus()).isEqualTo(401);
        assertThat(bearer(Jwts.wrongAudience("u", "CONTRACT_READ")).getStatus()).isEqualTo(401);
        assertThat(bearer(Jwts.wrongKey("u", "CONTRACT_READ")).getStatus()).isEqualTo(401);
        assertThat(bearer("not-a-jwt").getStatus()).isEqualTo(401);
        MockHttpServletRequest basic = rq("GET", "/v1/things");
        basic.addHeader("Authorization", "Basic abc");
        assertThat(run(basic).getStatus()).isEqualTo(401);
    }

    static MockHttpServletResponse bearer(String token) throws Exception {
        MockHttpServletRequest r = rq("GET", "/v1/things");
        r.addHeader("Authorization", "Bearer " + token);
        return run(r);
    }

    @Test
    void mediaTypeAndQueryChecksComeBeforeForbidden() throws Exception {
        // D28: 401, 405, 406, 415, 413, 400, then 403.
        MockHttpServletRequest r = rq("POST", "/v1/things/a");
        r.addHeader("X-Api-Key", "key-u");
        r.addHeader("Accept", "text/html");
        assertThat(run(r).getStatus()).isEqualTo(406);
        MockHttpServletRequest q = rq("GET", "/v1/things");
        q.addHeader("Authorization", "Bearer " + Jwts.token("u"));
        q.setQueryString("bogus=1");
        assertThat(run(q).getStatus()).isEqualTo(400);
    }

    @Test
    void acceptAndContentTypeChecks() throws Exception {
        MockHttpServletRequest a = key("POST", "/v1/things/a");
        a.addHeader("Accept", "text/html");
        assertThat(run(a).getStatus()).isEqualTo(406);
        MockHttpServletRequest bad = key("POST", "/v1/things/a");
        bad.addHeader("Accept", "%%%");
        assertThat(run(bad).getStatus()).isEqualTo(406);
        MockHttpServletRequest noType = key("POST", "/v1/things/a");
        noType.setContent("{}".getBytes());
        assertThat(run(noType).getStatus()).isEqualTo(415);
        MockHttpServletRequest xml = key("POST", "/v1/things/a");
        xml.setContentType("application/xml");
        xml.setContent("<a/>".getBytes());
        assertThat(run(xml).getStatus()).isEqualTo(415);
        MockHttpServletRequest ok = key("POST", "/v1/things/a");
        ok.setContentType("application/json; charset=utf-8");
        ok.addHeader("Accept", "application/json, */*;q=0.1");
        ok.setContent("{}".getBytes());
        assertThat(run(ok).getStatus()).isEqualTo(200);
    }

    @Test
    void optionalBodyWithoutContentTypePasses() throws Exception {
        assertThat(run(key("POST", "/v1/things/search")).getStatus()).isEqualTo(200);
    }

    @Test
    void sizeLimitGives413() throws Exception {
        MockHttpServletRequest r = rq("POST", "/v1/upload");
        r.addHeader("Authorization", "Bearer " + Jwts.token("u", "CONTRACT_WRITE"));
        r.setContentType("multipart/form-data; boundary=x");
        r.setContent(new byte[2000]);
        assertThat(run(r).getStatus()).isEqualTo(413);
    }

    @Test
    void unknownQueryParameterGives400() throws Exception {
        MockHttpServletRequest r = key("POST", "/v1/things/search");
        r.setQueryString("page=1&foo=2&&bar");
        MockHttpServletResponse rs = run(r);
        assertThat(rs.getStatus()).isEqualTo(400);
        assertThat(rs.getContentAsString()).contains("\"field\":\"foo\"", "\"field\":\"bar\"");
    }

    @Test
    void queryNamesAreDecoded() {
        assertThat(GateFilter.queryNames("a%20b=1&c")).containsExactly("a b", "c");
        assertThat(GateFilter.queryNames(null)).isEmpty();
        assertThat(GateFilter.queryNames("%zz=1")).containsExactly("%zz");
    }

    @Test
    void pathVariablesAreKept() throws Exception {
        MockHttpServletRequest r = key("POST", "/v1/things/abc");
        r.setContentType("application/json");
        r.setContent("{}".getBytes());
        run(r);
        assertThat(GateFilter.pathVariables(r)).containsEntry("id", "abc");
        assertThat(GateFilter.pathVariables(rq("GET", "/x"))).isEmpty();
        assertThat(Caller.of(r).kind()).isEqualTo(Auth.API_KEY);
        assertThat(Caller.of(rq("GET", "/x")).canWrite()).isFalse();
    }

    static MockHttpServletRequest key(String method, String path) {
        MockHttpServletRequest r = rq(method, path);
        r.addHeader("X-Api-Key", "key-c");
        return r;
    }
}
