package eu.simpl.offboarding.web;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Writes RFC 9457 problem answers with exactly type, title, status, detail and instance (D4), one structured log
 * line per refused call with the correlation id (A19, OFFB-11/AC4) and the refused-call counter (D113).
 */
@Component
public class Problems {
    public static final String CORRELATION_ATTR = "offboarding.correlationId";
    private static final Logger LOG = LoggerFactory.getLogger(Problems.class);
    private static final Pattern PARTICIPANT = Pattern.compile("^/v1/participants/([^/]+)");
    private static final Map<String, String> TITLES = Map.ofEntries(
            Map.entry("invalidInput", "Invalid input"),
            Map.entry("authenticationRequired", "Authentication required"),
            Map.entry("accessDenied", "Access denied"),
            Map.entry("resourceNotFound", "Resource not found"),
            Map.entry("notAcceptable", "Not acceptable"),
            Map.entry("invalidState", "Invalid state"),
            Map.entry("resourceInUse", "Resource in use"),
            Map.entry("sameOperator", "Same operator"),
            Map.entry("payloadTooLarge", "Payload too large"),
            Map.entry("unsupportedMediaType", "Unsupported media type"),
            Map.entry("internalError", "Internal error"),
            Map.entry("dependencyUnavailable", "Dependency unavailable"),
            Map.entry("methodNotAllowed", "Method not allowed"));

    private final ObjectMapper json;
    private final MeterRegistry meters;

    public Problems(ObjectMapper json, MeterRegistry meters) {
        this.json = json;
        this.meters = meters;
    }

    public static String correlationId(HttpServletRequest req) {
        Object id = req.getAttribute(CORRELATION_ATTR);
        if (id == null) {
            id = UUID.randomUUID().toString();
            req.setAttribute(CORRELATION_ATTR, id);
        }
        return id.toString();
    }

    public Map<String, Object> body(HttpServletRequest req, int status, String type, String detail) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("type", "urn:problem-type:simpl:offboarding:" + type);
        b.put("title", TITLES.getOrDefault(type, "Error"));
        b.put("status", status);
        b.put("detail", detail == null ? "" : detail.length() > 1000 ? detail.substring(0, 1000) : detail);
        b.put("instance", "urn:uuid:" + correlationId(req));
        return b;
    }

    public void write(HttpServletRequest req, HttpServletResponse res, int status, String type, String detail)
            throws IOException {
        Map<String, Object> b = body(req, status, type, detail);
        refused(req, status, type);
        res.setStatus(status);
        res.setContentType("application/problem+json");
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(json.writeValueAsString(b));
    }

    /** Log line and counter for a call that is refused or fails (no attempt is recorded for it). */
    public void refused(HttpServletRequest req, int status, String type) {
        String op = operationId(req.getMethod(), req.getRequestURI());
        meters.counter("offboarding_refused_requests_total", "operation", op, "status", String.valueOf(status))
                .increment();
        Matcher m = PARTICIPANT.matcher(req.getRequestURI() == null ? "" : req.getRequestURI());
        String pid = m.find() ? m.group(1) : "";
        LOG.atWarn().addKeyValue("correlationId", correlationId(req)).addKeyValue("operation", op)
                .addKeyValue("participantId", pid.length() > 64 ? pid.substring(0, 64) : pid)
                .addKeyValue("status", status).addKeyValue("problemType", type)
                .addKeyValue("userId", userId()).log("call refused");
    }

    static String userId() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.getPrincipal() instanceof Jwt j ? j.getSubject() : "";
    }

    public static String operationId(String method, String uri) {
        String u = uri == null ? "" : uri;
        if (u.matches("^/v1/participants/[^/]+/offboardings/?$")) {
            return "POST".equals(method) ? "offboardParticipant" : "unknown";
        }
        if (u.matches("^/v1/participants/[^/]+/offboardings/[^/]+/?$")) {
            return "GET".equals(method) ? "getOffboarding" : "unknown";
        }
        if (u.matches("^/v1/participants/[^/]+/forcedOffboardingRequests/?$")) {
            return "POST".equals(method) ? "createForcedOffboardingRequest"
                    : "GET".equals(method) ? "listForcedOffboardingRequests" : "unknown";
        }
        if (u.matches("^/v1/participants/[^/]+/forcedOffboardingRequests/[^/]+/confirmation/?$")) {
            return "POST".equals(method) ? "confirmForcedOffboardingRequest" : "unknown";
        }
        if (u.matches("^/v1/participants/[^/]+/forcedOffboardingRequests/[^/]+/cancellation/?$")) {
            return "POST".equals(method) ? "cancelForcedOffboardingRequest" : "unknown";
        }
        return "unknown";
    }
}
