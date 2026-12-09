package eu.europa.ec.simpl.offboarding.web;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Every error in the problem format of D4; no stack trace, no host name (OFFB-3/AC8). */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {
    private static final Logger LOG = LogManager.getLogger(ApiExceptionHandler.class);
    private final CallLog callLog;

    public ApiExceptionHandler(CallLog callLog) {
        this.callLog = callLog;
    }

    private ResponseEntity<Problem> answer(HttpServletRequest req, ProblemType t, String detail, String allow) {
        callLog.call(req, t.status(), t.code());
        ResponseEntity.BodyBuilder b =
                ResponseEntity.status(t.status()).contentType(MediaType.valueOf("application/problem+json"));
        if (allow != null) {
            b.header(HttpHeaders.ALLOW, allow);
        }
        return b.body(Problem.of(t, detail));
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Problem> api(ApiException e, HttpServletRequest req) {
        return answer(req, e.type(), e.getMessage(), e.allow());
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    ResponseEntity<Problem> store(Exception e, HttpServletRequest req) {
        LOG.error("store unavailable: {}", e.getClass().getSimpleName());
        return answer(req, ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<Problem> notFound(Exception e, HttpServletRequest req) {
        return answer(req, ProblemType.RESOURCE_NOT_FOUND, "The resource does not exist", null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<Problem> method(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        return answer(req, ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path", null);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    ResponseEntity<Problem> notAcceptable(Exception e, HttpServletRequest req) {
        return answer(req, ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type", null);
    }

    @ExceptionHandler({
        HttpMediaTypeNotSupportedException.class,
        org.springframework.http.InvalidMediaTypeException.class
    })
    ResponseEntity<Problem> mediaType(Exception e, HttpServletRequest req) {
        return answer(req, ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json", null);
    }

    /**
     * A Content-Type the container cannot parse (multipart/form-data without a boundary) fails while the parameters
     * are read: a refused request, not a server error (REG-004, run 6 fuzzing; D120, AD-15).
     */
    @ExceptionHandler({
        org.apache.tomcat.util.http.InvalidParameterException.class,
        org.springframework.web.multipart.MultipartException.class
    })
    ResponseEntity<Problem> unreadableRequest(Exception e, HttpServletRequest req) {
        return answer(
                req, ProblemType.INVALID_INPUT, "The request cannot be read: its Content-Type is not valid", null);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Problem> unexpected(Exception e, HttpServletRequest req) {
        LOG.error("unexpected error", e);
        return answer(req, ProblemType.INTERNAL_ERROR, "An unexpected error occurred", null);
    }
}
