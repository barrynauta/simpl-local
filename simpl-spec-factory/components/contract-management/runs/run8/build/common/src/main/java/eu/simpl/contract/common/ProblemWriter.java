package eu.simpl.contract.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.slf4j.event.Level;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.json.JsonMapper;

/** Writes RFC 9457 problem answers and the one log line per 4xx and 5xx of D27. */
public class ProblemWriter {

    public static final String PROBLEM_JSON = "application/problem+json";
    private static final Logger LOG = LoggerFactory.getLogger("eu.simpl.contract.problem");

    private final JsonMapper mapper;

    public ProblemWriter(JsonMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * Builds the problem body.
     *
     * @param request the request
     * @param exception the problem
     * @return JSON bytes
     */
    public byte[] body(HttpServletRequest request, ApiException exception) {
        ProblemType type = exception.type();
        Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("type", type.uri());
        problem.put("title", type.title());
        problem.put("status", type.status());
        problem.put("detail", exception.getMessage() == null ? type.title() : exception.getMessage());
        problem.put("instance", request.getRequestURI());
        problem.put("correlationId", CorrelationIdFilter.current(request));
        if (!exception.errors().isEmpty()) {
            problem.put("errors", exception.errors());
        }
        return mapper.writeValueAsBytes(problem);
    }

    /**
     * Writes the problem from a filter.
     *
     * @param request the request
     * @param response the response
     * @param exception the problem
     * @throws IOException when the answer cannot be written
     */
    public void write(HttpServletRequest request, HttpServletResponse response, ApiException exception)
            throws IOException {
        log(request, exception, null);
        response.setStatus(exception.type().status());
        exception.headers().forEach(response::setHeader);
        if (exception.type() == ProblemType.UNAUTHORIZED) {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        }
        response.setContentType(PROBLEM_JSON);
        response.getOutputStream().write(body(request, exception));
    }

    /**
     * Builds the problem answer of a controller advice.
     *
     * @param request the request
     * @param exception the problem
     * @param cause the original exception for the log, may be null
     * @return the answer
     */
    public ResponseEntity<byte[]> entity(HttpServletRequest request, ApiException exception, Throwable cause) {
        log(request, exception, cause);
        ResponseEntity.BodyBuilder builder =
                ResponseEntity.status(exception.type().status()).header(HttpHeaders.CONTENT_TYPE, PROBLEM_JSON);
        exception.headers().forEach(builder::header);
        if (exception.type() == ProblemType.UNAUTHORIZED) {
            builder.header(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        }
        return builder.body(body(request, exception));
    }

    private void log(HttpServletRequest request, ApiException exception, Throwable cause) {
        int status = exception.type().status();
        Level level = levelOf(status);
        var event = LOG.atLevel(level)
                .addKeyValue("correlationId", CorrelationIdFilter.current(request))
                .addKeyValue("operation", request.getAttribute(GateFilter.OPERATION_ATTRIBUTE))
                .addKeyValue("status", status)
                .addKeyValue("problemType", exception.type().uri())
                .addKeyValue("method", request.getMethod())
                .addKeyValue("path", request.getRequestURI());
        String negotiationId = MDC.get("contractNegotiationId");
        if (negotiationId != null) {
            event = event.addKeyValue("contractNegotiationId", negotiationId);
        }
        String agreementId = MDC.get("contractAgreementId");
        if (agreementId != null) {
            event = event.addKeyValue("contractAgreementId", agreementId);
        }
        if (cause != null && status >= 500) {
            event = event.setCause(cause);
        }
        String kind =
                status == 401 || status == 403 ? "Security event: access refused" : "Request answered with a problem";
        event.log(kind);
    }

    static Level levelOf(int status) {
        if (status >= 500) {
            return Level.ERROR;
        }
        if (status == 401 || status == 403) {
            return Level.WARN;
        }
        return Level.INFO;
    }
}
