package eu.europa.ec.simpl.schemamanager.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Writes Problem Details (RFC 9457, application/problem+json) straight to the response, so that an
 * error answer never depends on content negotiation. Every error path of the component uses it.
 */
@Component
public class ProblemWriter {

    /** Media type of problems. */
    public static final String MEDIA_TYPE = "application/problem+json";

    private final ObjectMapper objectMapper;

    /** @param objectMapper the JSON mapper */
    public ProblemWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * @param type problem type
     * @param detail detail text, safe for the caller
     * @param issues validation issues, may be empty
     * @return the problem body
     */
    public Map<String, Object> body(ProblemType type, String detail, List<ValidationIssue> issues) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", type.type());
        body.put("href", type.href());
        body.put("title", type.title());
        body.put("status", type.status());
        body.put("detail", detail);
        body.put("instance", "urn:uuid:" + UUID.randomUUID());
        if (issues != null && !issues.isEmpty()) {
            body.put("issues", issues);
        }
        return body;
    }

    /**
     * @param response the response, not committed
     * @param type problem type
     * @param detail detail text
     * @param issues validation issues, may be empty
     * @throws IOException when the response cannot be written
     */
    public void write(HttpServletResponse response, ProblemType type, String detail, List<ValidationIssue> issues)
            throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.resetBuffer();
        response.setStatus(type.status());
        response.setContentType(MEDIA_TYPE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Vary", "Accept");
        objectMapper.writeValue(response.getOutputStream(), body(type, detail, issues));
        response.flushBuffer();
    }
}
