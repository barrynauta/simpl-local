package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Populates the request context before the security chain so every answer, a refused one included,
 * carries a correlation id (A19, D127) and W3C trace context (D139). The operator's bearer token is
 * kept to forward to the JSON neighbours; the agent calls carry none (mTLS). On the way out it writes
 * one structured log line per call (OFFB-11, AC4).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(CorrelationFilter.class);
    private static final Pattern PARTICIPANT_PATH = Pattern.compile("/v1/participants/([^/]+)");
    private static final Pattern TRACEPARENT =
            Pattern.compile("^([0-9a-f]{2})-([0-9a-f]{32})-([0-9a-f]{16})-([0-9a-f]{2})$");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RequestContext ctx;

    public CorrelationFilter(RequestContext ctx) {
        this.ctx = ctx;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String correlationId = request.getHeader("X-Correlation-Id");
        if (correlationId == null || !validCorrelationId(correlationId)) {
            correlationId = UUID.randomUUID().toString();
        }
        ctx.correlationId(correlationId);
        MDC.put("correlationId", correlationId);

        Trace trace = trace(request.getHeader("traceparent"), request.getHeader("tracestate"));
        ctx.traceId(trace.traceId());
        ctx.spanId(trace.spanId());
        ctx.traceparent(trace.traceparent());
        ctx.tracestate(trace.tracestate());
        MDC.put("traceId", trace.traceId());
        MDC.put("spanId", trace.spanId());

        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            ctx.operatorToken(authorization.substring("Bearer ".length()));
        }

        response.setHeader("X-Correlation-Id", correlationId);
        response.setHeader("traceparent", trace.traceparent());
        if (trace.tracestate() != null) {
            response.setHeader("tracestate", trace.tracestate());
        }

        try {
            chain.doFilter(request, response);
        } finally {
            logCall(request, response);
            ctx.clear();
            MDC.remove("correlationId");
            MDC.remove("traceId");
            MDC.remove("spanId");
        }
    }

    private void logCall(HttpServletRequest request, HttpServletResponse response) {
        String participantId = null;
        Matcher m = PARTICIPANT_PATH.matcher(request.getRequestURI());
        if (m.find()) {
            participantId = m.group(1);
        }
        String userId = ctx.operatorId();
        try {
            MDC.put("participantId", participantId);
            MDC.put("status", String.valueOf(response.getStatus()));
            if (userId != null) {
                MDC.put("userId", userId);
            }
            log.info("{} {} answered {}", request.getMethod(), request.getRequestURI(), response.getStatus());
        } finally {
            MDC.remove("participantId");
            MDC.remove("status");
            MDC.remove("userId");
        }
    }

    private static boolean validCorrelationId(String value) {
        if (value.length() < 1 || value.length() > 64) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!(Character.isLetterOrDigit(c) || c == '-')) {
                return false;
            }
        }
        return true;
    }

    /** A W3C traceparent parsed, or a fresh trace when the header is absent or malformed (D139). */
    private static Trace trace(String traceparent, String tracestate) {
        String traceId;
        String spanId;
        String flags;
        if (traceparent != null) {
            Matcher m = TRACEPARENT.matcher(traceparent.trim());
            if (m.matches()) {
                traceId = m.group(2);
                spanId = randomHex(8);
                flags = m.group(4);
                return new Trace(traceId, spanId, "00-" + traceId + "-" + spanId + "-" + flags, tracestate);
            }
        }
        traceId = randomHex(16);
        spanId = randomHex(8);
        flags = "01";
        return new Trace(traceId, spanId, "00-" + traceId + "-" + spanId + "-" + flags, tracestate);
    }

    private static String randomHex(int bytes) {
        byte[] b = new byte[bytes];
        RANDOM.nextBytes(b);
        StringBuilder sb = new StringBuilder(bytes * 2);
        for (byte value : b) {
            sb.append(String.format("%02x", value));
        }
        return sb.toString();
    }

    private record Trace(String traceId, String spanId, String traceparent, String tracestate) {}
}
