package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.client.CallContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import lombok.extern.log4j.Log4j2;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * First filter of every request (D127, D139): takes X-Correlation-Id when it is 1 to 64 characters of
 * [A-Za-z0-9-], else a new UUID; continues or starts the W3C trace; puts correlationId, traceId and spanId in the
 * log context; echoes X-Correlation-Id on the response; writes one access log line when the request ends.
 */
@Log4j2
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationFilter extends OncePerRequestFilter {

    /** The caller's user id, kept on the request while the security context still holds it. */
    public static final String USER_ID = "offboarding.userId";

    static final Pattern CORRELATION = Pattern.compile("[A-Za-z0-9-]{1,64}");
    static final Pattern TRACEPARENT = Pattern.compile("00-([0-9a-f]{32})-([0-9a-f]{16})-([0-9a-f]{2})");
    private static final String ZERO_TRACE = "0".repeat(32);
    private static final String ZERO_SPAN = "0".repeat(16);

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return true;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(CallContext.CORRELATION_HEADER);
        String correlationId = header != null && CORRELATION.matcher(header).matches()
                ? header
                : UUID.randomUUID().toString();
        String traceId = null;
        String parent = request.getHeader("traceparent");
        if (parent != null) {
            var m = TRACEPARENT.matcher(parent.trim());
            if (m.matches() && !ZERO_TRACE.equals(m.group(1)) && !ZERO_SPAN.equals(m.group(2))) {
                traceId = m.group(1);
            }
        }
        if (traceId == null) {
            traceId = hex(16);
        }
        String spanId = hex(8);
        ThreadContext.put(CallContext.CORRELATION_ID, correlationId);
        ThreadContext.put(CallContext.TRACE_ID, traceId);
        ThreadContext.put(CallContext.SPAN_ID, spanId);
        response.setHeader(CallContext.CORRELATION_HEADER, correlationId);
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            Object kept = request.getAttribute(USER_ID);
            String user = kept != null ? kept.toString() : userId();
            java.util.Map<String, Object> http = new java.util.LinkedHashMap<>();
            http.put("method", request.getMethod());
            http.put("path", request.getRequestURI());
            http.put("status", response.getStatus());
            http.put("durationMs", millis);
            http.put("userId", user);
            AccessMessage message = new AccessMessage(String.format(
                    "%s %s answered %d in %d ms by %s",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), millis, user));
            message.with("event", "request");
            message.with("http", http);
            log.info(message);
            ThreadContext.clearMap();
        }
    }

    /** The access line as a map message: short text, and the call itself as the member 'http' (D127). */
    static final class AccessMessage extends org.apache.logging.log4j.message.MapMessage<AccessMessage, Object> {
        private final String text;

        AccessMessage(String text) {
            this.text = text;
        }

        @Override
        public String getFormattedMessage() {
            return text;
        }

        @Override
        public void formatTo(StringBuilder buffer) {
            buffer.append(text);
        }

        @Override
        public String getFormattedMessage(String[] formats) {
            return text;
        }
    }

    /** Keeps the caller's user id on the request for the access line (the security context is cleared first). */
    public static void keepUser(HttpServletRequest request) {
        if (request.getAttribute(USER_ID) == null) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null
                    && auth.isAuthenticated()
                    && !(auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
                request.setAttribute(USER_ID, auth.getName());
            }
        }
    }

    private static String userId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "anonymous" : auth.getName();
    }

    static String hex(int bytes) {
        byte[] b = new byte[bytes];
        do {
            ThreadLocalRandom.current().nextBytes(b);
        } while (isZero(b));
        return HexFormat.of().formatHex(b);
    }

    private static boolean isZero(byte[] b) {
        for (byte x : b) {
            if (x != 0) {
                return false;
            }
        }
        return true;
    }
}
