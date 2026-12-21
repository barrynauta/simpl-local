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
import org.slf4j.MDC;
import org.slf4j.event.Level;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes RFC 9457 problem answers (D27) and the one structured log line per 4xx and 5xx answer.
 * The log line never carries tokens, keys, emails, names, reasons or credential content.
 */
public class ProblemResponder {

    public static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;
    private static final Logger LOG = LoggerFactory.getLogger("problem");

    private final JsonMapper mapper;

    public ProblemResponder(JsonMapper mapper) {
        this.mapper = mapper;
    }

    public byte[] body(HttpServletRequest request, ApiException problem) {
        Map<String, Object> body = new LinkedHashMap<>();
        ProblemType type = problem.type();
        body.put("type", type.uri());
        body.put("title", type.title());
        body.put("status", type.status());
        body.put("detail", problem.getMessage());
        body.put("instance", request.getRequestURI());
        body.put("correlationId", MDC.get(CorrelationIdFilter.MDC_KEY));
        List<FieldProblem> errors = problem.errors();
        if (!errors.isEmpty()) {
            body.put("errors", errors);
        }
        return mapper.writeValueAsBytes(body);
    }

    /** Builds the answer for a controller advice. */
    public ResponseEntity<byte[]> entity(HttpServletRequest request, ApiException problem) {
        return entity(request, problem, null);
    }

    /** Builds the answer for a controller advice and logs the cause with its stack trace (CODE-29). */
    public ResponseEntity<byte[]> entity(HttpServletRequest request, ApiException problem, Throwable cause) {
        log(request, problem, cause);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(PROBLEM_JSON);
        problem.headers().forEach(headers::set);
        return ResponseEntity.status(problem.type().status()).headers(headers).body(body(request, problem));
    }

    /** Writes the answer directly, for filters that run before the dispatcher. */
    public void write(HttpServletRequest request, HttpServletResponse response, ApiException problem)
            throws IOException {
        log(request, problem, null);
        byte[] bytes = body(request, problem);
        response.setStatus(problem.type().status());
        response.setContentType(PROBLEM_JSON.toString());
        problem.headers().forEach(response::setHeader);
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
        response.flushBuffer();
    }

    public void log(HttpServletRequest request, ApiException problem, Throwable cause) {
        int status = problem.type().status();
        Level level = levelFor(status);
        // correlationId comes from the MDC; adding it again as a key-value makes the ECS encoder drop the line
        LoggingEventBuilder event = LOG.atLevel(level)
                .addKeyValue("operation", String.valueOf(request.getAttribute(RequestAttributes.OPERATION)))
                .addKeyValue("httpMethod", request.getMethod())
                .addKeyValue("status", status)
                .addKeyValue("problemType", problem.type().uri());
        Object vars = request.getAttribute(RequestAttributes.PATH_VARIABLES);
        if (vars instanceof Map<?, ?> map) {
            addId(event, map, "contractNegotiationId");
            addId(event, map, "contractAgreementId");
        }
        if (cause != null) {
            event = event.setCause(cause);
        }
        String kind =
                status == 401 || status == 403 ? "security event: access refused" : "request answered with a problem";
        event.log(kind + " (" + status + " " + problem.type().title() + ")");
    }

    private static void addId(LoggingEventBuilder event, Map<?, ?> vars, String name) {
        Object value = vars.get(name);
        if (value != null) {
            event.addKeyValue(name, value.toString());
        }
    }

    static Level levelFor(int status) {
        if (status >= 500) {
            return Level.ERROR;
        }
        if (status == 401 || status == 403) {
            return Level.WARN;
        }
        return Level.INFO;
    }

    public static String utf8(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public static HttpHeaders problemHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(PROBLEM_JSON);
        return headers;
    }
}
