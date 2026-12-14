package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.service.OffboardingMetrics;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes every refusal as application/problem+json with exactly type, title, status, detail and instance (D113),
 * and counts it in offboarding_refused_requests_total (D144). The instance is a fresh urn:uuid.
 */
@Log4j2
@Component
public class ProblemWriter {

    public static final String OPERATION = "offboarding.operation";
    public static final String PROBLEM_JSON = "application/problem+json";

    private final JsonMapper json = JsonMapper.builder().build();
    private final OffboardingMetrics metrics;

    public ProblemWriter(OffboardingMetrics metrics) {
        this.metrics = metrics;
    }

    public static Map<String, Object> body(ProblemType type, String detail) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", ProblemType.PREFIX + type.code());
        body.put("title", type.title());
        body.put("status", type.status());
        body.put("detail", detail == null ? type.title() + "." : detail);
        body.put("instance", "urn:uuid:" + UUID.randomUUID());
        return body;
    }

    public void count(HttpServletRequest request, ProblemType type) {
        CorrelationFilter.keepUser(request);
        Object operation = request.getAttribute(OPERATION);
        if (operation == null) {
            // Refusals before the gate (401, 403) still belong to the operation of their route (D144).
            operation = Route.match(request.getRequestURI())
                    .map(m -> m.route().operations().get(request.getMethod()))
                    .orElse(null);
        }
        metrics.refusal(operation == null ? "unknown" : operation.toString(), type);
        log.info("Refused {} {}: {} {}", request.getMethod(), request.getRequestURI(), type.status(), type.code());
    }

    public void write(HttpServletRequest request, HttpServletResponse response, ProblemType type, String detail)
            throws IOException {
        if (response.isCommitted()) {
            return;
        }
        count(request, type);
        response.resetBuffer();
        response.setStatus(type.status());
        response.setContentType(PROBLEM_JSON);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getOutputStream().write(json.writeValueAsBytes(body(type, detail)));
        response.flushBuffer();
    }
}
