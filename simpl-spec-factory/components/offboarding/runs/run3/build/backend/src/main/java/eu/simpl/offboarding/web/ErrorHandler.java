package eu.simpl.offboarding.web;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Every error answer in the D4 form, with no stack trace or host name (OFFB-3/AC8). */
@RestControllerAdvice
public class ErrorHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ErrorHandler.class);
    private final Problems problems;

    public ErrorHandler(Problems problems) {
        this.problems = problems;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<byte[]> api(ApiException e, HttpServletRequest request) {
        return problems.entity(request, e.type(), e.getMessage());
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<byte[]> notFound(Exception e, HttpServletRequest request) {
        return problems.entity(request, ProblemType.RESOURCE_NOT_FOUND, "The resource does not exist");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<byte[]> method(Exception e, HttpServletRequest request) {
        return problems.entity(request, ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<byte[]> unexpected(Exception e, HttpServletRequest request) {
        LOG.error("Unexpected error", e);
        return problems.entity(request, ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
    }
}
