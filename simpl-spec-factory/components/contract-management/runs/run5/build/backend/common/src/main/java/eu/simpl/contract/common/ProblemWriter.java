package eu.simpl.contract.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.web.servlet.HandlerMapping;
import tools.jackson.databind.ObjectMapper;

/** Writes RFC 9457 problem answers (D27) and the one log line per 4xx and 5xx. */
public class ProblemWriter {

    public static final String PROBLEM_JSON = "application/problem+json";
    private static final Logger LOG = LoggerFactory.getLogger(ProblemWriter.class);
    private static final List<String> BUSINESS_IDS = List.of("contractNegotiationId", "contractAgreementId");

    private final ObjectMapper mapper;

    public ProblemWriter(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public Map<String, Object> body(ApiException ex, HttpServletRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", ex.code().type());
        body.put("title", ex.code().title());
        body.put("status", ex.code().status().value());
        body.put("detail", ex.getMessage());
        body.put("instance", request.getRequestURI());
        body.put("correlationId", Correlation.current());
        if (!ex.violations().isEmpty()) {
            body.put("errors", ex.violations());
        }
        return body;
    }

    public void write(ApiException ex, HttpServletRequest request, HttpServletResponse response) throws IOException {
        log(ex, request);
        response.resetBuffer();
        response.setStatus(ex.code().status().value());
        response.setContentType(PROBLEM_JSON);
        response.setHeader(Correlation.HEADER, Correlation.current());
        response.getOutputStream().write(mapper.writeValueAsBytes(body(ex, request)));
        response.flushBuffer();
    }

    void log(ApiException ex, HttpServletRequest request) {
        int status = ex.code().status().value();
        boolean security = status == 401 || status == 403;
        Level level = status >= 500 ? Level.ERROR : security ? Level.WARN : Level.INFO;
        LoggingEventBuilder event = LOG.atLevel(level)
                .addKeyValue("operation", operation(request))
                .addKeyValue("status", status)
                .addKeyValue("problemType", ex.code().type());
        event = withBusinessIds(event, request);
        if (!ex.violations().isEmpty()) {
            // Field names only, never the values a caller sent.
            event = event.addKeyValue(
                    "invalidFields",
                    ex.violations().stream().map(FieldViolation::field).toList());
        }
        if (status >= 500 && ex.getCause() != null) {
            event = event.setCause(ex.getCause());
        }
        event.log(security ? "Security event: request refused" : "Request answered with a problem");
    }

    static LoggingEventBuilder withBusinessIds(LoggingEventBuilder event, HttpServletRequest request) {
        LoggingEventBuilder result = event;
        if (request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE) instanceof Map<?, ?> map) {
            for (String id : BUSINESS_IDS) {
                if (map.get(id) != null) {
                    result = result.addKeyValue(id, map.get(id));
                }
            }
        }
        return result;
    }

    static String operation(HttpServletRequest request) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        return request.getMethod() + " " + (pattern != null ? pattern : request.getRequestURI());
    }
}
