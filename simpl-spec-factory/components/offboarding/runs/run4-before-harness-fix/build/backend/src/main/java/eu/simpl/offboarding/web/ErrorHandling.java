package eu.simpl.offboarding.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.boot.webmvc.error.ErrorController;

/** Every error answer in the D4 problem form; never a stack trace or a host name (OFFB-3/AC8). */
public final class ErrorHandling {

    private static final Logger LOG = LoggerFactory.getLogger(ErrorHandling.class);
    private static final MediaType PROBLEM = MediaType.parseMediaType(Problems.MEDIA_TYPE);

    private ErrorHandling() {
    }

    static ResponseEntity<Map<String, Object>> answer(HttpServletRequest request, ProblemType type, String detail) {
        request.setAttribute(Problems.ATTR_PROBLEM, type.code());
        return ResponseEntity.status(type.status()).contentType(PROBLEM).body(Problems.body(type, detail));
    }

    /** Exceptions thrown by controllers and services. */
    @RestControllerAdvice
    public static class Advice {

        @ExceptionHandler(ApiException.class)
        ResponseEntity<Map<String, Object>> api(HttpServletRequest request, ApiException e) {
            return answer(request, e.type(), e.getMessage());
        }

        @ExceptionHandler(DataAccessException.class)
        ResponseEntity<Map<String, Object>> store(HttpServletRequest request, DataAccessException e) {
            LOG.warn("Store unavailable: {}", e.getClass().getSimpleName());
            return answer(request, ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable");
        }

        @ExceptionHandler(NoResourceFoundException.class)
        ResponseEntity<Map<String, Object>> notFound(HttpServletRequest request) {
            return answer(request, ProblemType.RESOURCE_NOT_FOUND, "No resource at this path");
        }

        @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
        ResponseEntity<Map<String, Object>> method(HttpServletRequest request) {
            return answer(request, ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path");
        }

        @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
        ResponseEntity<Map<String, Object>> notAcceptable(HttpServletRequest request) {
            return answer(request, ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type");
        }

        @ExceptionHandler(Exception.class)
        ResponseEntity<Map<String, Object>> unexpected(HttpServletRequest request, Exception e) {
            LOG.error("Unexpected error", e);
            return answer(request, ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
        }
    }

    /** Errors that reach the servlet container's /error dispatch. */
    @RestController
    public static class Errors implements ErrorController {

        @RequestMapping("/error")
        ResponseEntity<Map<String, Object>> error(HttpServletRequest request) {
            Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
            int status = code instanceof Integer i ? i : 500;
            return answer(request, ProblemType.forStatus(status), status >= 500 ? "An unexpected error occurred" : "The request is not valid");
        }
    }
}
