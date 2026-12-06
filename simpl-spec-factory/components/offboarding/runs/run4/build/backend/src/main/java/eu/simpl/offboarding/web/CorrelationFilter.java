package eu.simpl.offboarding.web;

import eu.simpl.offboarding.config.SecurityConfig;
import eu.simpl.offboarding.observability.CallContext;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.logstash.logback.argument.StructuredArguments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * First filter of every call: correlation id and trace context (D127, D139), the X-Correlation-Id answer
 * header, and one structured log line per API call with the status, participant id and caller (A19, OFFB-11/AC4);
 * refused calls are counted for the alert (D113).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger("offboarding.calls");
    private static final Pattern PARTICIPANT = Pattern.compile("^/v1/participants/([^/]+)");

    private final MeterRegistry meters;

    public CorrelationFilter(MeterRegistry meters) {
        this.meters = meters;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        CallContext.start(request.getHeader(CallContext.CORRELATION_HEADER), request.getHeader(CallContext.TRACEPARENT));
        response.setHeader(CallContext.CORRELATION_HEADER, CallContext.correlationId());
        try {
            chain.doFilter(request, response);
        } finally {
            logCall(request, response, (System.nanoTime() - start) / 1_000_000);
            CallContext.clear();
        }
    }

    private void logCall(HttpServletRequest request, HttpServletResponse response, long millis) {
        int status = response.getStatus();
        Map<String, Object> call = new LinkedHashMap<>();
        call.put("method", request.getMethod());
        call.put("path", truncate(request.getRequestURI()));
        call.put("operation", request.getAttribute(RequestGateFilter.ATTR_OPERATION));
        Matcher m = PARTICIPANT.matcher(request.getRequestURI());
        call.put("participantId", m.find() ? truncate(m.group(1)) : null);
        call.put("status", status);
        call.put("userId", request.getAttribute(SecurityConfig.ATTR_USER));
        Object problem = request.getAttribute(Problems.ATTR_PROBLEM);
        call.put("problemType", problem);
        call.put("durationMs", millis);
        if (status >= 400 && problem != null) {
            meters.counter("offboarding_refused_calls", "reason", String.valueOf(problem)).increment();
        }
        LOG.info("API call answered {}", status, StructuredArguments.keyValue("call", call));
    }

    private static String truncate(String value) {
        return value == null || value.length() <= 200 ? value : value.substring(0, 200);
    }
}
