package eu.simpl.contract.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import eu.simpl.contract.common.outbound.DependencyException;
import eu.simpl.contract.common.security.ApiKeys;
import eu.simpl.contract.common.security.RouteTable;
import jakarta.servlet.RequestDispatcher;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class WebTest {
    static final JsonMapper M = new JsonMapper();
    final ProblemWriter writer = new ProblemWriter(M);
    final GlobalExceptionHandler handler = new GlobalExceptionHandler(writer);

    static MockHttpServletRequest rq() {
        MockHttpServletRequest r = new MockHttpServletRequest("POST", "/contract/v1/x");
        r.setAttribute(ProblemWriter.ATTR_IDS, Map.of("contractNegotiationId", "n1", "other", "z"));
        return r;
    }

    JsonNode body(MockHttpServletResponse rs) throws IOException {
        return M.readTree(rs.getContentAsString());
    }

    @Test
    void problemTypesSplitOnColon() {
        assertThat(ProblemType.CONFLICT.uri()).isEqualTo("urn:problem-type:simpl:conflict");
        for (ProblemType t : ProblemType.values()) {
            assertThat(ProblemType.fromUri(t.uri())).isEqualTo(t);
            assertThat(t.title()).isNotBlank();
        }
        assertThat(ProblemType.fromUri("https://x/conflict")).isNull();
        assertThat(ProblemType.fromUri(null)).isNull();
        assertThat(ProblemType.fromUri("urn:problem-type:simpl:nope")).isNull();
    }

    @Test
    void everyHandlerWritesOneProblem() throws Exception {
        Object[][] cases = {
            {new ApiException(ProblemType.CONFLICT, "c"), 409},
            {ApiException.badRequest("f", "m"), 400},
            {ApiException.notFound("n"), 404},
            {ApiException.internal("i"), 500},
            {
                new DependencyException(
                        "wallet", DependencyException.Kind.TIMEOUT, 0, "Secure storage location unavailable"),
                500
            },
            {new HttpMessageNotReadableException("x", new ServletServerHttpRequest(rq())), 400},
            {
                new HttpMessageNotReadableException(
                        "x", new PayloadTooLargeException(), new ServletServerHttpRequest(rq())),
                413
            },
            {new MaxUploadSizeExceededException(1), 413},
            {new MultipartException("m"), 400},
            {new MultipartException("m", new MaxUploadSizeExceededException(1)), 413},
            {new DataAccessResourceFailureException("db"), 500},
            {new CannotCreateTransactionException("tx"), 500},
            {new IllegalStateException("x", new SQLException("s")), 500},
            {new IllegalStateException("x"), 500},
            {new RuntimeException(new PayloadTooLargeException()), 413},
        };
        for (Object[] c : cases) {
            MockHttpServletResponse rs = new MockHttpServletResponse();
            Exception e = (Exception) c[0];
            if (e instanceof ApiException a) {
                handler.api(a, rq(), rs);
            } else if (e instanceof DependencyException d) {
                handler.dependency(d, rq(), rs);
            } else if (e instanceof HttpMessageNotReadableException h) {
                handler.unreadable(h, rq(), rs);
            } else if (e instanceof MaxUploadSizeExceededException) {
                handler.tooLarge(rq(), rs);
            } else if (e instanceof MultipartException) {
                handler.multipart(e, rq(), rs);
            } else if (e instanceof DataAccessResourceFailureException
                    || e instanceof CannotCreateTransactionException) {
                handler.store(e, rq(), rs);
            } else {
                handler.any(e, rq(), rs);
            }
            assertThat(rs.getStatus()).as(e.toString()).isEqualTo(c[1]);
            assertThat(rs.getContentType()).startsWith("application/problem+json");
            JsonNode b = body(rs);
            assertThat(b.get("status").asInt()).isEqualTo(c[1]);
            assertThat(b.get("type").stringValue()).startsWith("urn:problem-type:simpl:");
            assertThat(b.get("instance").stringValue()).isEqualTo("/contract/v1/x");
            assertThat(b.get("correlationId").stringValue()).isNotBlank();
        }
    }

    @Test
    void simpleHandlers() throws Exception {
        int[] expected = {415, 406, 405, 404, 400};
        MockHttpServletResponse[] r = new MockHttpServletResponse[5];
        for (int i = 0; i < 5; i++) {
            r[i] = new MockHttpServletResponse();
        }
        handler.mediaType(rq(), r[0]);
        handler.notAcceptable(rq(), r[1]);
        handler.method(rq(), r[2]);
        handler.noResource(rq(), r[3]);
        handler.parameter(rq(), r[4]);
        for (int i = 0; i < 5; i++) {
            assertThat(r[i].getStatus()).isEqualTo(expected[i]);
        }
    }

    @Test
    void dependencyDetailIsTheDecidedText() throws Exception {
        MockHttpServletResponse rs = new MockHttpServletResponse();
        handler.dependency(
                new DependencyException("wallet", DependencyException.Kind.SERVER_ERROR, 507)
                        .withDetail("Secure storage location is full"),
                rq(),
                rs);
        assertThat(body(rs).get("detail").stringValue()).isEqualTo("Secure storage location is full");
        DependencyException d = new DependencyException("x", DependencyException.Kind.CONNECTION, 0);
        assertThat(d.publicDetail()).isEqualTo(Messages.DEPENDENCY);
        assertThat(d.neighbour()).isEqualTo("x");
        assertThat(d.status()).isZero();
    }

    @Test
    void badRequestCarriesErrors() throws Exception {
        MockHttpServletResponse rs = new MockHttpServletResponse();
        handler.api(ApiException.badRequest("consumerId", "missing"), rq(), rs);
        assertThat(body(rs).get("errors").get(0).get("field").stringValue()).isEqualTo("consumerId");
    }

    @Test
    void committedResponseIsLeftAlone() throws Exception {
        MockHttpServletResponse rs = new MockHttpServletResponse();
        rs.setCommitted(true);
        writer.write(rq(), rs, ProblemType.CONFLICT, "x", List.of());
        assertThat(rs.getContentAsString()).isEmpty();
    }

    @Test
    void errorPageMapsContainerStatuses() throws Exception {
        ErrorPageController c = new ErrorPageController(writer);
        int[][] map = {
            {400, 400},
            {401, 401},
            {403, 403},
            {404, 404},
            {405, 405},
            {406, 406},
            {413, 413},
            {415, 415},
            {418, 400},
            {503, 500}
        };
        for (int[] m : map) {
            MockHttpServletRequest r = rq();
            r.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, m[0]);
            MockHttpServletResponse rs = new MockHttpServletResponse();
            c.error(r, rs);
            assertThat(rs.getStatus()).isEqualTo(m[1]);
        }
        MockHttpServletResponse rs = new MockHttpServletResponse();
        c.error(rq(), rs);
        assertThat(rs.getStatus()).isEqualTo(500);
    }

    @Test
    void correlationIdIsTakenOrMade() throws Exception {
        assertThat(Correlation.accept("abc-123")).isEqualTo("abc-123");
        assertThat(Correlation.accept("bad id!")).hasSize(36);
        assertThat(Correlation.accept("x".repeat(65))).hasSize(36);
        assertThat(Correlation.accept(null)).hasSize(36);
        String tp = "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01";
        assertThat(Correlation.traceIdOf(tp)).isEqualTo("4bf92f3577b34da6a3ce929d0e0e4736");
        assertThat(Correlation.traceIdOf("00-" + "0".repeat(32) + "-00f067aa0ba902b7-01"))
                .hasSize(32)
                .isNotEqualTo("0".repeat(32));
        assertThat(Correlation.traceIdOf("junk")).hasSize(32);
        MDC.clear();
        assertThat(Correlation.outgoingTraceparent()).matches("^00-[0-9a-f]{32}-[0-9a-f]{16}-01$");
        Correlation.set("c1", "4bf92f3577b34da6a3ce929d0e0e4736");
        assertThat(Correlation.current()).isEqualTo("c1");
        assertThat(Correlation.outgoingTraceparent()).startsWith("00-4bf92f3577b34da6a3ce929d0e0e4736-");
        Correlation.clear();
        assertThat(Correlation.current()).hasSize(36);

        MockHttpServletRequest r = rq();
        r.addHeader(Correlation.HEADER, "given-1");
        MockHttpServletResponse rs = new MockHttpServletResponse();
        new CorrelationFilter().doFilter(r, rs, new MockFilterChain());
        assertThat(rs.getHeader(Correlation.HEADER)).isEqualTo("given-1");
    }

    @Test
    void params() {
        assertThat(Params.integer(null, "p", 7, 0, 10)).isEqualTo(7);
        assertThat(Params.integer(" 3", "p", 7, 0, 10)).isEqualTo(3);
        assertThatThrownBy(() -> Params.integer("11", "p", 7, 0, 10)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Params.integer("x", "p", 7, 0, 10)).isInstanceOf(ApiException.class);
        assertThat(Params.enumValue(null, "e", ProblemType.class)).isNull();
        assertThat(Params.enumValue("CONFLICT", "e", ProblemType.class)).isEqualTo(ProblemType.CONFLICT);
        assertThatThrownBy(() -> Params.enumValue("conflict", "e", ProblemType.class))
                .isInstanceOf(ApiException.class);
        assertThat(Params.text(null, "t", 3)).isNull();
        assertThat(Params.text("ab", "t", 3)).isEqualTo("ab");
        assertThatThrownBy(() -> Params.text("", "t", 3)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Params.text("abcd", "t", 3)).isInstanceOf(ApiException.class);
        Params.single(Map.of("a", new String[] {"1"}));
        assertThatThrownBy(() -> Params.single(Map.of("a", new String[] {"1", "2"})))
                .isInstanceOf(ApiException.class);
        assertThat(Params.json(201, Map.of()).getStatusCode().value()).isEqualTo(201);
        assertThat(Params.none()).isEmpty();
    }

    @Test
    void healthShowsGroupsOnlyAndFollowsTheStore() {
        JdbcTemplate up = mock(JdbcTemplate.class);
        when(up.queryForObject(anyString(), eq(Integer.class))).thenReturn(1);
        var ok = new HealthController(up).health();
        assertThat(ok.getStatusCode().value()).isEqualTo(200);
        assertThat(ok.getBody())
                .containsEntry("status", "UP")
                .containsKey("groups")
                .doesNotContainKey("components");
        JdbcTemplate down = mock(JdbcTemplate.class);
        when(down.queryForObject(anyString(), eq(Integer.class)))
                .thenThrow(new DataAccessResourceFailureException("down"));
        assertThat(new HealthController(down).health().getStatusCode().value()).isEqualTo(503);
        assertThat(new HealthController(down).liveness().getStatusCode().value())
                .isEqualTo(200);
    }

    @Test
    void openApiIsServedFromTheClasspath() throws Exception {
        OpenApiController c = new OpenApiController();
        assertThat(new String(c.openapi().getBody())).contains("openapi");
        assertThatThrownBy(c::asyncapi).isInstanceOf(ApiException.class);
    }

    @Test
    void wiring() {
        WebConfig config = new WebConfig();
        ProblemWriter w = config.problemWriter(M);
        var tokens = config.tokenVerifier("http://127.0.0.1:1/jwks", "iss", "aud");
        assertThat(config.correlationFilter().getFilter()).isNotNull();
        assertThat(config.gateFilter(new RouteTable(List.of()), new ApiKeys(Map.of()), tokens, w)
                        .getFilter())
                .isNotNull();
        assertThat(config.jsonErrorValve()).isNotNull();
        assertThat(tokens.verify("x")).isNull();
        assertThat(new MethodParameter[0]).isEmpty();
    }
}
