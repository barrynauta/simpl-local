package eu.simpl.offboarding.web;

import eu.simpl.offboarding.domain.ApiException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.databind.ObjectMapper;

/** Maps every error to a problem answer; no stack trace or host name leaves the service (OFFB-3/AC8). */
@RestControllerAdvice
@RestController
public class ErrorHandling implements ErrorController {
    private static final Logger LOG = LoggerFactory.getLogger(ErrorHandling.class);
    private static final MediaType PROBLEM = MediaType.parseMediaType("application/problem+json");

    private final Problems problems;
    private final ObjectMapper json;

    public ErrorHandling(Problems problems, ObjectMapper json) {
        this.problems = problems;
        this.json = json;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<String> api(ApiException e, HttpServletRequest req) {
        return problem(req, e.status(), e.type(), e.getMessage());
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<String> store(DataAccessException e, HttpServletRequest req) {
        LOG.warn("store not available: {}", e.getClass().getSimpleName());
        return problem(req, 503, "dependencyUnavailable", "The store of the Offboarding service is not available.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<String> method(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        ResponseEntity<String> r = problem(req, 405, "methodNotAllowed", "The method is not allowed here.");
        HttpHeaders h = new HttpHeaders();
        h.putAll(r.getHeaders());
        if (e.getSupportedHttpMethods() != null) {
            h.setAllow(e.getSupportedHttpMethods());
        }
        return new ResponseEntity<>(r.getBody(), h, r.getStatusCode());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<String> noResource(NoResourceFoundException e, HttpServletRequest req) {
        return problem(req, 404, "resourceNotFound", "No such resource.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> other(Exception e, HttpServletRequest req) {
        if (e instanceof org.springframework.web.ErrorResponse er && er.getStatusCode().is4xxClientError()) {
            int s = er.getStatusCode().value();
            return problem(req, s, s == 404 ? "resourceNotFound" : s == 406 ? "notAcceptable"
                    : s == 415 ? "unsupportedMediaType" : s == 413 ? "payloadTooLarge" : "invalidInput",
                    "The request could not be processed.");
        }
        LOG.error("unexpected error, correlation id {}", Problems.correlationId(req), e);
        return problem(req, 500, "internalError", "An unexpected error occurred.");
    }

    /** Errors raised outside Spring MVC (container level). */
    @RequestMapping("/error")
    public ResponseEntity<String> error(HttpServletRequest req) {
        Object code = req.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int s = code instanceof Integer i ? i : 500;
        String type = switch (s) {
            case 400 -> "invalidInput";
            case 401 -> "authenticationRequired";
            case 403 -> "accessDenied";
            case 404 -> "resourceNotFound";
            case 405 -> "methodNotAllowed";
            case 406 -> "notAcceptable";
            case 413 -> "payloadTooLarge";
            case 415 -> "unsupportedMediaType";
            case 503 -> "dependencyUnavailable";
            default -> s >= 500 ? "internalError" : "invalidInput";
        };
        return problem(req, s, type, "The request could not be processed.");
    }

    private ResponseEntity<String> problem(HttpServletRequest req, int status, String type, String detail) {
        Map<String, Object> body = problems.body(req, status, type, detail);
        problems.refused(req, status, type);
        return ResponseEntity.status(status).contentType(PROBLEM).body(json.writeValueAsString(body));
    }
}
