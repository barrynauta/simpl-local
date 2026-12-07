package eu.simpl.offboarding.web;

import eu.simpl.offboarding.observability.Json;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Writes problem answers in the D4 form: exactly type, title, status, detail and instance. */
public final class Problems {

    public static final String MEDIA_TYPE = "application/problem+json";
    public static final String ATTR_PROBLEM = "offboarding.problemType";

    private Problems() {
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

    public static void write(HttpServletRequest request, HttpServletResponse response, ProblemType type, String detail) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        if (request != null) {
            request.setAttribute(ATTR_PROBLEM, type.code());
        }
        response.resetBuffer();
        response.setStatus(type.status());
        response.setContentType(MEDIA_TYPE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        byte[] bytes = Json.write(body(type, detail)).getBytes(StandardCharsets.UTF_8);
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
        response.flushBuffer();
    }
}
