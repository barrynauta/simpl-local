package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.observability.RefusalLog;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.json.JsonMapper;

/** Writes the D4 problem form: exactly type, title, status, detail and instance; logs and counts the refusal. */
public class ProblemWriter {
    public static final String PROBLEM_JSON = "application/problem+json";
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final RefusalLog refusals;

    public ProblemWriter(RefusalLog refusals) {
        this.refusals = refusals;
    }

    public static Map<String, Object> body(ProblemType type, String detail) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", type.uri());
        body.put("title", type.title());
        body.put("status", type.status());
        String text = detail == null || detail.isBlank() ? type.title() : detail;
        body.put("detail", text.length() > 1000 ? text.substring(0, 1000) : text);
        body.put("instance", "urn:uuid:" + UUID.randomUUID());
        return body;
    }

    public void write(HttpServletRequest request, HttpServletResponse response, ProblemType type, String detail)
            throws IOException {
        refusals.refused(request, type);
        if (response.isCommitted()) {
            return;
        }
        response.resetBuffer();
        response.setStatus(type.status());
        response.setContentType(PROBLEM_JSON);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getOutputStream().write(JSON.writeValueAsBytes(body(type, detail)));
        response.flushBuffer();
    }

    public ResponseEntity<Object> entity(HttpServletRequest request, ProblemType type, String detail) {
        refusals.refused(request, type);
        return ResponseEntity.status(type.status())
                .header("Content-Type", PROBLEM_JSON)
                .body(body(type, detail));
    }
}
