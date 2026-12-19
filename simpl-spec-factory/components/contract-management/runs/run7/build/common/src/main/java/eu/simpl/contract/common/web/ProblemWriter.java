package eu.simpl.contract.common.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import tools.jackson.databind.ObjectMapper;

/** Writes RFC 9457 problem bodies (D27) and the one log line per 4xx and 5xx. */
public class ProblemWriter {
    public static final String MEDIA_TYPE = "application/problem+json";
    public static final String ATTR_OPERATION = "cm.operation";
    public static final String ATTR_IDS = "cm.businessIds";
    private static final Logger LOG = LoggerFactory.getLogger("problem");
    private final ObjectMapper mapper;

    public ProblemWriter(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public Map<String, Object> body(
            HttpServletRequest request, ProblemType type, String detail, List<FieldError> errors) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", type.uri());
        body.put("title", type.title());
        body.put("status", type.status());
        body.put("detail", detail);
        body.put("instance", request.getRequestURI());
        body.put("correlationId", Correlation.current());
        if (errors != null && !errors.isEmpty()) {
            body.put(
                    "errors",
                    errors.stream()
                            .map(e -> Map.of("field", e.field(), "message", e.message()))
                            .toList());
        }
        return body;
    }

    public void write(
            HttpServletRequest request,
            HttpServletResponse response,
            ProblemType type,
            String detail,
            List<FieldError> errors)
            throws IOException {
        log(request, type);
        if (response.isCommitted()) {
            return;
        }
        response.resetBuffer();
        response.setStatus(type.status());
        response.setContentType(MEDIA_TYPE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        byte[] bytes = mapper.writeValueAsBytes(body(request, type, detail, errors));
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
        response.flushBuffer();
    }

    @SuppressWarnings("unchecked")
    void log(HttpServletRequest request, ProblemType type) {
        Level level;
        if (type.status() >= 500) {
            level = Level.ERROR;
        } else if (type == ProblemType.UNAUTHORIZED || type == ProblemType.FORBIDDEN) {
            level = Level.WARN;
        } else {
            level = Level.INFO;
        }
        var event = LOG.atLevel(level)
                .addKeyValue("operation", String.valueOf(request.getAttribute(ATTR_OPERATION)))
                .addKeyValue("status", type.status())
                .addKeyValue("problemType", type.uri());
        Object ids = request.getAttribute(ATTR_IDS);
        if (ids instanceof Map<?, ?> map) {
            for (Map.Entry<String, String> e : ((Map<String, String>) map).entrySet()) {
                if (e.getKey().equals("contractNegotiationId") || e.getKey().equals("contractAgreementId")) {
                    event = event.addKeyValue(e.getKey(), e.getValue());
                }
            }
        }
        String message = type == ProblemType.UNAUTHORIZED || type == ProblemType.FORBIDDEN
                ? "security event: request refused"
                : "request answered with a problem";
        event.log(message);
    }
}
