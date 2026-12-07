package eu.simpl.offboarding.web;

import eu.simpl.offboarding.domain.ProblemType;
import eu.simpl.offboarding.store.Json;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Writes every error answer in the D4 form (application/problem+json with exactly type, title, status, detail and
 * instance) and counts it for the alert of D113.
 */
@Component
public class ProblemWriter {

    public static final String PROBLEM_JSON = "application/problem+json";

    private final MeterRegistry meters;

    public ProblemWriter(MeterRegistry meters) {
        this.meters = meters;
    }

    public void write(HttpServletRequest request, HttpServletResponse response, ProblemType type, String detail)
            throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.resetBuffer();
        response.setStatus(type.status());
        response.setContentType(PROBLEM_JSON);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        byte[] body = Json.write(body(type, detail)).getBytes(StandardCharsets.UTF_8);
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
        response.flushBuffer();
        request.setAttribute(RequestAttributes.PROBLEM_TYPE, type.uri());
        Counter.builder("offboarding.refused.requests")
                .description("Refused calls per operation and status (D113)")
                .tag("operation", OperationIds.of(request.getMethod(), request.getRequestURI()))
                .tag("status", String.valueOf(type.status()))
                .register(meters).increment();
    }

    public static Map<String, Object> body(ProblemType type, String detail) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type.uri());
        m.put("title", type.title());
        m.put("status", type.status());
        String d = detail == null || detail.isBlank() ? type.title() : detail;
        m.put("detail", d.length() > 1000 ? d.substring(0, 1000) : d);
        m.put("instance", "urn:uuid:" + UUID.randomUUID());
        return m;
    }
}
