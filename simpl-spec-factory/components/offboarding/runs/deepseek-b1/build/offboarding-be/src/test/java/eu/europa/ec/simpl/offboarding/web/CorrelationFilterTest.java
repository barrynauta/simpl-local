package eu.europa.ec.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;

@ExtendWith(MockitoExtension.class)
class CorrelationFilterTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain chain;

    private RequestContext ctx;
    private CorrelationFilter filter;

    @BeforeEach
    void setUp() {
        ctx = new RequestContext();
        filter = new CorrelationFilter(ctx);
        lenient().when(request.getRequestURI()).thenReturn("/v1/participants/p1/offboardings");
        lenient().when(request.getMethod()).thenReturn("POST");
        lenient().when(response.getStatus()).thenReturn(201);
    }

    @Test
    void generatesACorrelationIdWhenAbsent() throws Exception {
        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(response).setHeader(eq("X-Correlation-Id"), captor.capture());
        assertThat(captor.getValue()).matches("[0-9a-f-]{36}");
        verify(response).setHeader(eq("traceparent"), anyString());
    }

    @Test
    void reusesAValidCorrelationId() throws Exception {
        lenient().when(request.getHeader("X-Correlation-Id")).thenReturn("abc-123");

        filter.doFilter(request, response, chain);

        verify(response).setHeader("X-Correlation-Id", "abc-123");
    }

    @Test
    void regeneratesOnInvalidCorrelationId() throws Exception {
        lenient().when(request.getHeader("X-Correlation-Id")).thenReturn("not valid!");

        filter.doFilter(request, response, chain);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(response).setHeader(eq("X-Correlation-Id"), captor.capture());
        assertThat(captor.getValue()).isNotEqualTo("not valid!").matches("[0-9a-f-]{36}");
    }

    @Test
    void setsOperatorTokenFromBearerAuthorization() throws Exception {
        lenient().when(request.getHeader("X-Correlation-Id")).thenReturn("abc-123");
        lenient().when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer the-token");
        AtomicReference<String> token = new AtomicReference<>();
        doAnswer(invocation -> {
                    token.set(ctx.operatorToken());
                    return null;
                })
                .when(chain)
                .doFilter(request, response);

        filter.doFilter(request, response, chain);

        assertThat(token.get()).isEqualTo("the-token");
    }

    @Test
    void doesNotSetOperatorTokenForNonBearerAuthorization() throws Exception {
        lenient().when(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Basic dXNlcjpwYXNz");
        AtomicReference<String> token = new AtomicReference<>();
        doAnswer(invocation -> {
                    token.set(ctx.operatorToken());
                    return null;
                })
                .when(chain)
                .doFilter(request, response);

        filter.doFilter(request, response, chain);

        assertThat(token.get()).isNull();
    }

    @Test
    void reusesTraceIdFromAValidTraceparent() throws Exception {
        String traceId = "a".repeat(32);
        lenient().when(request.getHeader("traceparent")).thenReturn("00-" + traceId + "-" + "b".repeat(16) + "-01");

        filter.doFilter(request, response, chain);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(response).setHeader(eq("traceparent"), captor.capture());
        assertThat(captor.getValue()).startsWith("00-" + traceId + "-");
        assertThat(captor.getValue()).hasSize(55);
    }

    @Test
    void generatesAFreshTraceWhenTraceparentIsMalformed() throws Exception {
        lenient().when(request.getHeader("traceparent")).thenReturn("garbage");

        filter.doFilter(request, response, chain);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(response).setHeader(eq("traceparent"), captor.capture());
        assertThat(captor.getValue()).matches("00-[0-9a-f]{32}-[0-9a-f]{16}-01");
    }

    @Test
    void forwardsTracestateWhenPresent() throws Exception {
        lenient().when(request.getHeader("tracestate")).thenReturn("vendor=value");

        filter.doFilter(request, response, chain);

        verify(response).setHeader("tracestate", "vendor=value");
    }
}
