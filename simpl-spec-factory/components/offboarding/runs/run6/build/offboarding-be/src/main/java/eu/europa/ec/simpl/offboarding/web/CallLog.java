package eu.europa.ec.simpl.offboarding.web;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.message.MapMessage;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * One structured log line per call (A19, S5, C25, OFFB-11/AC4) and the refused-call counter of D144. Members are
 * fields of the JSON line, never a serialised string (A26).
 */
@Component
public class CallLog {
    private static final Logger LOG = LogManager.getLogger("offboarding.calls");
    private final MeterRegistry registry;

    public CallLog(MeterRegistry registry) {
        this.registry = registry;
    }

    public void call(HttpServletRequest request, int status, String problemCode) {
        if (request.getAttribute(RequestContext.LOGGED) != null) {
            return;
        }
        request.setAttribute(RequestContext.LOGGED, Boolean.TRUE);
        String operation = operation(request);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("event", status >= 400 ? "call.refused" : "call");
        m.put("operation", operation);
        m.put("method", request.getMethod());
        m.put("status", status);
        put(m, "participantId", RequestContext.attr(request, RequestContext.PARTICIPANT));
        put(m, "problemType", problemCode);
        put(m, "userId", userId());
        put(m, "correlationId", RequestContext.attr(request, RequestContext.CORRELATION));
        MapMessage<?, Object> msg = new MapMessage<>(m);
        if (status >= 500) {
            LOG.error(msg);
        } else if (status >= 400) {
            LOG.warn(msg);
        } else {
            LOG.info(msg);
        }
        if (status >= 400 && problemCode != null) {
            Counter.builder("offboarding_refused_requests_total")
                    .description("Refused calls (D144)")
                    .tag("operation", operation)
                    .tag("status", Integer.toString(status))
                    .tag("reason", problemCode)
                    .register(registry)
                    .increment();
        }
    }

    public static String operation(HttpServletRequest request) {
        String op = RequestContext.attr(request, RequestContext.OPERATION);
        return op == null ? "unknown" : op;
    }

    private static String userId() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null
                && a.isAuthenticated()
                && a.getPrincipal() instanceof org.springframework.security.oauth2.jwt.Jwt jwt) {
            return jwt.getSubject();
        }
        return null;
    }

    private static void put(Map<String, Object> m, String k, Object v) {
        if (v != null) {
            m.put(k, v);
        }
    }
}
