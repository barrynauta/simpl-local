package eu.europa.ec.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import eu.europa.ec.simpl.offboarding.domain.Enums.RequestState;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.observability.RefusalLog;
import eu.europa.ec.simpl.offboarding.web.RequestGuard.Param;
import eu.europa.ec.simpl.offboarding.web.RequestGuard.Refusal;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class WebUnitTest {
    final ProblemWriter problems = new ProblemWriter(new RefusalLog(new SimpleMeterRegistry()));

    @Test
    void mediaTypeAndAccept() {
        assertThat(RequestGuard.mediaType("application/json; charset=utf-8")).isNull();
        assertThat(RequestGuard.mediaType("Application/JSON")).isNull();
        assertThat(RequestGuard.mediaType(null).type()).isEqualTo(ProblemType.UNSUPPORTED_MEDIA_TYPE);
        assertThat(RequestGuard.mediaType("application/xml").type()).isEqualTo(ProblemType.UNSUPPORTED_MEDIA_TYPE);
        assertThat(RequestGuard.mediaType("text/json").type()).isEqualTo(ProblemType.UNSUPPORTED_MEDIA_TYPE);
        assertThat(RequestGuard.mediaType("???").type()).isEqualTo(ProblemType.UNSUPPORTED_MEDIA_TYPE);
        assertThat(RequestGuard.accept(List.of())).isNull();
        assertThat(RequestGuard.accept(List.of("*/*"))).isNull();
        assertThat(RequestGuard.accept(List.of("text/html", "application/problem+json")))
                .isNull();
        assertThat(RequestGuard.accept(List.of("application/*;q=0.5"))).isNull();
        assertThat(RequestGuard.accept(List.of("application/json;q=0")).type()).isEqualTo(ProblemType.NOT_ACCEPTABLE);
        assertThat(RequestGuard.accept(List.of("text/html")).type()).isEqualTo(ProblemType.NOT_ACCEPTABLE);
        assertThat(RequestGuard.accept(List.of("not a type")).type()).isEqualTo(ProblemType.NOT_ACCEPTABLE);
    }

    @Test
    void pathIdsAndQuery() {
        String id = "123e4567-e89b-12d3-a456-426614174000";
        assertThat(RequestGuard.pathIds(List.of(id, id.toUpperCase()), List.of("a", "b")))
                .isNull();
        assertThat(RequestGuard.pathIds(List.of(id, "x"), List.of("a", "b")).detail())
                .contains("'b'");
        assertThat(RequestGuard.query(null)).isEmpty();
        assertThat(RequestGuard.query("")).isEmpty();
        assertThat(RequestGuard.query("a=1&&b&c=x+y%20z"))
                .containsExactly(new Param("a", "1"), new Param("b", ""), new Param("c", "x y z"));
        assertThat(RequestGuard.query("a=%")).isNull();
        assertThat(RequestGuard.query("a=%4")).isNull();
        assertThat(RequestGuard.query("a=%zz")).isNull();
        assertThat(RequestGuard.query("a=%C3%28")).isNull();
        assertThat(RequestGuard.query("=1")).isNull();
        assertThat(RequestGuard.query("%C3%A9=%E2%82%AC")).containsExactly(new Param("é", "€"));
        assertThat(RequestGuard.query("n=é")).containsExactly(new Param("n", "é"));
        assertThat(RequestGuard.states(
                        List.of(new Param("states", "PENDING"), new Param("x", "y"), new Param("states", "EXPIRED"))))
                .containsExactly(RequestState.PENDING, RequestState.EXPIRED);
        assertThat(RequestGuard.states(List.of(new Param("states", "PENDING"), new Param("states", "PENDING"))))
                .isNull();
        assertThat(RequestGuard.states(List.of(new Param("states", "pending")))).isNull();
    }

    static String reason(String body, Refusal[] holder) {
        return RequestGuard.reason(body == null ? null : body.getBytes(StandardCharsets.UTF_8), holder);
    }

    @Test
    void reasonBody() {
        Refusal[] r = new Refusal[1];
        assertThat(reason("{\"reason\":\"" + "x".repeat(25) + "\"}", r)).hasSize(25);
        assertThat(r[0]).isNull();
        for (String bad : List.of(
                "",
                "{",
                "[1]",
                "{\"reason\":\"a\",\"reason\":\"b\"}",
                "{\"other\":1}",
                "{\"reason\":5}",
                "{\"reason\":\"short\"}",
                "{}",
                "{\"reason\":\"" + "y".repeat(25) + "\"} x",
                "null")) {
            r[0] = null;
            assertThat(reason(bad, r)).as(bad).isNull();
            assertThat(r[0].type()).as(bad).isEqualTo(ProblemType.INVALID_INPUT);
        }
        r[0] = null;
        assertThat(reason(null, r)).isNull();
        assertThat(r[0].detail()).contains("required");
        reason("{\"" + "\u0001n".repeat(40) + "\":1}", r);
        assertThat(r[0].detail()).doesNotContain("\u0001").hasSizeLessThan(80);
    }

    @Test
    void routesAndProblems() {
        assertThat(Routes.operation("GET", "/v1/participants/p/forcedOffboardingRequests"))
                .isEqualTo("listForcedOffboardingRequests");
        assertThat(Routes.operation("POST", "/v1/participants/p/forcedOffboardingRequests"))
                .isEqualTo("createForcedOffboardingRequest");
        assertThat(Routes.operation("DELETE", "/v1/participants/p/offboardings"))
                .isEqualTo("unknown");
        assertThat(Routes.operation("GET", "/x")).isEqualTo("unknown");
        assertThat(Routes.match("/v1/participants/p/offboardings/o")
                        .orElseThrow()
                        .ids())
                .containsExactly("p", "o");
        assertThat(Routes.match("/v1/participants/p/offboardings/o")
                        .orElseThrow()
                        .route()
                        .allow())
                .isEqualTo("GET");
        assertThat(ProblemErrorController.typeFor(404)).isEqualTo(ProblemType.RESOURCE_NOT_FOUND);
        assertThat(ProblemErrorController.typeFor(409)).isEqualTo(ProblemType.INVALID_STATE);
        assertThat(ProblemErrorController.typeFor(418)).isEqualTo(ProblemType.INVALID_INPUT);
        assertThat(ProblemErrorController.typeFor(502)).isEqualTo(ProblemType.INTERNAL_ERROR);
        ProblemErrorController errors = new ProblemErrorController(problems);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/error");
        assertThat(errors.error(request).getStatusCode().value()).isEqualTo(500);
        request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, 405);
        assertThat(errors.error(request).getStatusCode().value()).isEqualTo(405);
        assertThat(ProblemWriter.body(ProblemType.INVALID_INPUT, "d".repeat(1200))
                        .get("detail")
                        .toString())
                .hasSize(1000);
        assertThat(ProblemWriter.body(ProblemType.INVALID_INPUT, " ").get("detail"))
                .isEqualTo("Invalid input");
        assertThat(ProblemWriter.body(ProblemType.INVALID_INPUT, null).keySet())
                .containsExactly("type", "title", "status", "detail", "instance");
        ApiExceptionHandler handler = new ApiExceptionHandler(problems);
        assertThat(handler.store(new RuntimeException("x"), request)
                        .getStatusCode()
                        .value())
                .isEqualTo(503);
        assertThat(handler.unexpected(new Exception("x"), request)
                        .getStatusCode()
                        .value())
                .isEqualTo(500);
        assertThat(handler.refused(
                                new eu.europa.ec.simpl.offboarding.domain.OffboardingException(
                                        ProblemType.INTERNAL_ERROR, "x"),
                                request)
                        .getStatusCode()
                        .value())
                .isEqualTo(500);
    }

    @Test
    void unreadableContentTypeWithoutBody() throws Exception {
        // D161, REG-004: a request without a body whose Content-Type cannot be read answers 400, never 200 or 500
        assertThat(RequestGuard.unreadableContentType(null)).isNull();
        assertThat(RequestGuard.unreadableContentType(" ")).isNull();
        assertThat(RequestGuard.unreadableContentType("application/json")).isNull();
        assertThat(RequestGuard.unreadableContentType("multipart/form-data; boundary=x"))
                .isNull();
        assertThat(RequestGuard.unreadableContentType("multipart/form-data").type())
                .isEqualTo(ProblemType.INVALID_INPUT);
        assertThat(RequestGuard.unreadableContentType("???").type()).isEqualTo(ProblemType.INVALID_INPUT);
        RequestGuardFilter filter = new RequestGuardFilter(problems, 9001, 100);
        MockHttpServletRequest list = new MockHttpServletRequest(
                "GET", "/v1/participants/123e4567-e89b-12d3-a456-426614174000/forcedOffboardingRequests");
        list.setContentType("multipart/form-data");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(list, response, chain);
        assertThat(response.getStatus()).isEqualTo(400);
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void storeLostWhileOpeningATransactionIs503() {
        ApiExceptionHandler handler = new ApiExceptionHandler(problems);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/x");
        assertThat(handler.store(
                                new org.springframework.transaction.CannotCreateTransactionException("store down"),
                                request)
                        .getStatusCode()
                        .value())
                .isEqualTo(503);
    }

    @Test
    void problemWriterLeavesCommittedResponses() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setCommitted(true);
        problems.write(new MockHttpServletRequest("GET", "/x"), response, ProblemType.INVALID_INPUT, "d");
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void guardFilterOnTheManagementPort() throws Exception {
        RequestGuardFilter filter = new RequestGuardFilter(problems, 9001, 100);
        MockHttpServletRequest health = new MockHttpServletRequest("GET", "/health/liveness");
        health.setLocalPort(9001);
        FilterChain chain = mock(FilterChain.class);
        filter.doFilter(health, new MockHttpServletResponse(), chain);
        verify(chain).doFilter(any(), any());
        MockHttpServletRequest api = new MockHttpServletRequest("GET", "/v1/openapi.yaml");
        api.setLocalPort(9001);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain other = mock(FilterChain.class);
        filter.doFilter(api, response, other);
        assertThat(response.getStatus()).isEqualTo(404);
        verify(other, never()).doFilter(any(), any());

        MockHttpServletRequest chunked = new MockHttpServletRequest(
                "POST", "/v1/participants/123e4567-e89b-12d3-a456-426614174000/offboardings");
        chunked.addHeader("Transfer-Encoding", "chunked");
        chunked.setContentType("application/json");
        chunked.setContent(("{\"reason\":\"" + "z".repeat(200) + "\"}").getBytes(StandardCharsets.UTF_8));
        chunked.removeHeader("Content-Length");
        MockHttpServletResponse tooLarge = new MockHttpServletResponse();
        filter.doFilter(chunked, tooLarge, mock(FilterChain.class));
        assertThat(tooLarge.getStatus()).isIn(413);

        MockHttpServletRequest confirm = new MockHttpServletRequest(
                "POST",
                "/v1/participants/123e4567-e89b-12d3-a456-426614174000/forcedOffboardingRequests/x/confirmation");
        MockHttpServletResponse bad = new MockHttpServletResponse();
        filter.doFilter(confirm, bad, mock(FilterChain.class));
        assertThat(bad.getContentAsString()).contains("requestId");
    }

    @Test
    void correlation() throws Exception {
        assertThat(CorrelationFilter.correlationId("abc-1")).isEqualTo("abc-1");
        assertThat(CorrelationFilter.correlationId("bad id")).hasSize(36);
        assertThat(CorrelationFilter.correlationId(null)).hasSize(36);
        assertThat(CorrelationFilter.correlationId("x".repeat(65))).hasSize(36);
        String trace = "0af7651916cd43dd8448eb211c80319c";
        assertThat(CorrelationFilter.traceId(" 00-" + trace + "-b7ad6b7169203331-01 "))
                .isEqualTo(trace);
        assertThat(CorrelationFilter.traceId("00-" + "0".repeat(32) + "-b7ad6b7169203331-01"))
                .hasSize(32)
                .isNotEqualTo("0".repeat(32));
        assertThat(CorrelationFilter.traceId("junk")).hasSize(32);
        assertThat(CorrelationFilter.traceId(null)).hasSize(32);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/x");
        request.addHeader("X-Correlation-Id", "abc");
        MockHttpServletResponse response = new MockHttpServletResponse();
        new CorrelationFilter().doFilter(request, response, mock(FilterChain.class));
        assertThat(response.getHeader("X-Correlation-Id")).isEqualTo("abc");
        assertThat(Set.of(RequestGuardFilter.MANAGEMENT_PATHS.toArray())).contains("/health");
    }
}
