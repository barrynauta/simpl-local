package eu.simpl.onboarding.common;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Builds problem responses, both as MVC return values and directly on the servlet response (filters, security). */
@Component
public class ProblemResponses {

    public static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;

    private final JsonMapper jsonMapper;

    public ProblemResponses(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public static ResponseEntity<ProblemBody> entity(ProblemType type, String detail) {
        return entity(type, detail, new HttpHeaders());
    }

    public static ResponseEntity<ProblemBody> entity(ProblemType type, String detail, HttpHeaders headers) {
        return ResponseEntity.status(type.status())
                .headers(headers)
                .contentType(PROBLEM_JSON)
                .body(ProblemBody.of(type, detail));
    }

    /**
     * Writes a problem directly on the servlet response.
     *
     * @param response the response
     * @param type the problem type
     * @param detail the occurrence message
     * @throws IOException when the response cannot be written
     */
    public void write(HttpServletResponse response, ProblemType type, String detail) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.resetBuffer();
        response.setStatus(type.status().value());
        response.setContentType(PROBLEM_JSON.toString());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getOutputStream().write(jsonMapper.writeValueAsBytes(ProblemBody.of(type, detail)));
        response.flushBuffer();
    }
}
