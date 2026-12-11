package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.client.TraceHeaders;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

/** Correlation id (D127) and W3C trace context (D139) for every call; returned in the answer header. */
public class CorrelationFilter extends OncePerRequestFilter {
    static final Pattern CORRELATION = Pattern.compile("^[A-Za-z0-9-]{1,64}$");
    static final Pattern TRACEPARENT = Pattern.compile("^00-([0-9a-f]{32})-([0-9a-f]{16})-[0-9a-f]{2}$");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String correlationId = correlationId(request.getHeader(TraceHeaders.CORRELATION_ID));
        String traceId = traceId(request.getHeader(TraceHeaders.TRACEPARENT));
        MDC.put("correlationId", correlationId);
        MDC.put("traceId", traceId);
        MDC.put("spanId", TraceHeaders.randomHex(8));
        response.setHeader(TraceHeaders.CORRELATION_ID, correlationId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove("correlationId");
            MDC.remove("traceId");
            MDC.remove("spanId");
        }
    }

    static String correlationId(String header) {
        return header != null && CORRELATION.matcher(header).matches()
                ? header
                : UUID.randomUUID().toString();
    }

    static String traceId(String traceparent) {
        if (traceparent != null) {
            var m = TRACEPARENT.matcher(traceparent.trim());
            if (m.matches() && !m.group(1).equals("0".repeat(32))) {
                return m.group(1);
            }
        }
        return TraceHeaders.randomHex(16);
    }
}
