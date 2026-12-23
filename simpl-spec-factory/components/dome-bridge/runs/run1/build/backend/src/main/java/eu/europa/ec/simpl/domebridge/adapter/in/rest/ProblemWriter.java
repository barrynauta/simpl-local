package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import eu.europa.ec.simpl.domebridge.support.TraceContext;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Writes every error of the API in the one problem format (RFC 9457, AD-10), from filters and controllers alike. */
@Component
class ProblemWriter {

    private final JsonMapper json;

    ProblemWriter(JsonMapper json) {
        this.json = json;
    }

    void write(HttpServletResponse response, ProblemType type) throws IOException {
        write(response, new ProblemException(type));
    }

    void write(HttpServletResponse response, ProblemException problem) throws IOException {
        ProblemDetail body = ProblemDetail.forStatus(problem.type().status());
        body.setType(URI.create(problem.type().urn()));
        body.setTitle(problem.type().title());
        if (!problem.type().title().equals(problem.getMessage())) {
            body.setDetail(problem.getMessage());
        }
        body.setProperty("correlationId", TraceContext.correlationId());
        if (!problem.invalidParams().isEmpty()) {
            body.setProperty("invalidParams", problem.invalidParams());
        }
        if (problem.retryAfterSeconds() != null) {
            response.setHeader(
                    HttpHeaders.RETRY_AFTER, problem.retryAfterSeconds().toString());
        }
        response.setStatus(problem.type().status());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getOutputStream().write(json.writeValueAsString(body).getBytes(StandardCharsets.UTF_8));
    }
}
