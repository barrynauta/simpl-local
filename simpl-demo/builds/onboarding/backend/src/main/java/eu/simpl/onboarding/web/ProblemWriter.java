package eu.simpl.onboarding.web;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/** Writes RFC 9457 problem details with exactly the D4 members, bypassing content negotiation. */
public final class ProblemWriter {

    public static final String PROBLEM_JSON = "application/problem+json";
    private static final ObjectMapper MAPPER = JsonMapper.builder().build();

    private ProblemWriter() {}

    public static Map<String, Object> body(ProblemType type, String detail) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", type.uri());
        body.put("title", type.title());
        body.put("status", type.status());
        body.put("detail", detail == null || detail.isBlank() ? type.title() : detail);
        body.put("instance", "urn:uuid:" + UUID.randomUUID());
        return body;
    }

    public static String json(ProblemType type, String detail) {
        return MAPPER.writeValueAsString(body(type, detail));
    }

    public static void write(HttpServletResponse response, ProblemType type, String detail) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.resetBuffer();
        response.setStatus(type.status());
        response.setContentType(PROBLEM_JSON);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        SecurityHeaders.apply(response);
        byte[] bytes = json(type, detail).getBytes(StandardCharsets.UTF_8);
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
        response.flushBuffer();
    }
}
