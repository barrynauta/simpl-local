package eu.europa.ec.simpl.schemamanager.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.schemamanager.domain.ProblemType;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Writes RFC 9457 problem details (application/problem+json) straight to the response, so an error
 * answer never depends on content negotiation (a 406 or a 404 on a Turtle resource still gets its
 * problem body). Details never carry stack traces or infrastructure names (BLG-err-sanit).
 */
@Component
public class ProblemWriter {

    public static final String PROBLEM_JSON = "application/problem+json";

    private final ObjectMapper objectMapper;

    public ProblemWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Builds the problem body.
     *
     * @param type problem type
     * @param detail detail text
     * @param issues validation issues, may be empty
     * @return the body as an ordered map
     */
    public static Map<String, Object> body(ProblemType type, String detail, List<ValidationIssue> issues) {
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
     * Writes a problem answer.
     *
     * @param response the response
     * @param type problem type
     * @param detail detail text
     * @param issues validation issues
     * @throws IOException when the response cannot be written
     */
    public void write(HttpServletResponse response, ProblemType type, String detail, List<ValidationIssue> issues)
            throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.resetBuffer();
        response.setStatus(type.status());
        response.setContentType(PROBLEM_JSON);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Vary", "Accept");
        response.setHeader("Cache-Control", "no-store");
        objectMapper.writeValue(response.getOutputStream(), body(type, detail, issues));
        response.flushBuffer();
    }
}
