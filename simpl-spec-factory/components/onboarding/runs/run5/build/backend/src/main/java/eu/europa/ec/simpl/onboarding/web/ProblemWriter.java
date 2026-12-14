package eu.europa.ec.simpl.onboarding.web;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

/** Writes a problem+json body outside Spring MVC (filters), with the same members as the exception handler (D4). */
final class ProblemWriter {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private ProblemWriter() {}

    static void write(HttpServletResponse response, int status, String detail) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        java.net.URI type = ProblemTypes.typeFor(HttpStatus.valueOf(status));
        if (type != null) {
            body.put("type", type.toString());
        }
        HttpStatus resolved = HttpStatus.resolve(status);
        body.put("title", resolved == null ? "Error" : resolved.getReasonPhrase());
        body.put("status", status);
        body.put("detail", detail);
        body.put("instance", "urn:uuid:" + UUID.randomUUID());
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(MAPPER.writeValueAsString(body));
    }
}
