package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.exception.ProblemException;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.convert.ConversionFailedException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.validation.method.MethodValidationException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Answers every error as an RFC 9457 problem (D4), never a 5xx for a malformed request (D153), and
 * counts the refusal with its operation, status and reason (A19, D144).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LogManager.getLogger(GlobalExceptionHandler.class);

    private final Problems problems;
    private final Metrics metrics;
    private final OperationResolver operations;

    public GlobalExceptionHandler(Problems problems, Metrics metrics, OperationResolver operations) {
        this.problems = problems;
        this.metrics = metrics;
        this.operations = operations;
    }

    @ExceptionHandler(ProblemException.class)
    public ResponseEntity<Map<String, Object>> problem(ProblemException ex, HttpServletRequest request) {
        return answer(ex.getType(), ex.getMessage(), request);
    }

    @ExceptionHandler({
        MethodArgumentTypeMismatchException.class,
        MethodArgumentNotValidException.class,
        MethodValidationException.class,
        ConstraintViolationException.class,
        HttpMessageNotReadableException.class,
        MissingServletRequestParameterException.class,
        TypeMismatchException.class,
        ConversionFailedException.class,
        IllegalArgumentException.class
    })
    public ResponseEntity<Map<String, Object>> badRequest(Exception ex, HttpServletRequest request) {
        String detail =
                ex instanceof MethodArgumentTypeMismatchException mismatch && isPathParameter(mismatch.getName())
                        ? "Path parameter '" + mismatch.getName() + "' must be a UUID"
                        : "Invalid input";
        return answer(ProblemType.INVALID_INPUT, detail, request);
    }

    /**
     * A multipart Content-Type without a boundary fails before the body check (D120, D161). A request
     * that carries a body gets 415 unsupportedMediaType; an operation without a body (the forced
     * request list) gets 400 invalidInput. Never 500.
     */
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<Map<String, Object>> multipart(HttpServletRequest request) {
        if ("POST".equals(request.getMethod())
                || "PUT".equals(request.getMethod())
                || "PATCH".equals(request.getMethod())) {
            return answer(ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json", request);
        }
        return answer(ProblemType.INVALID_INPUT, "Invalid input", request);
    }

    /** Tomcat cannot read the parameters of a multipart request without a boundary (D161). */
    @ExceptionHandler(org.apache.tomcat.util.http.InvalidParameterException.class)
    public ResponseEntity<Map<String, Object>> invalidParameter(HttpServletRequest request) {
        return answer(ProblemType.INVALID_INPUT, "Invalid input", request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> unsupportedMediaType(HttpServletRequest request) {
        return answer(ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json", request);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Map<String, Object>> notAcceptable(HttpServletRequest request) {
        return answer(ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> methodNotAllowed(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        String allow = ex.getSupportedHttpMethods() == null
                ? ""
                : String.join(
                        ", ",
                        ex.getSupportedHttpMethods().stream()
                                .map(Object::toString)
                                .toList());
        String operation = operations.resolve(request);
        if (operation != null) {
            metrics.refused(operation, "405", ProblemType.METHOD_NOT_ALLOWED.suffix());
        }
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .header(HttpHeaders.ALLOW, allow)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problems.body(ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path"));
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<Map<String, Object>> notFound(HttpServletRequest request) {
        return answer(ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist", request);
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    public ResponseEntity<Map<String, Object>> dependencyUnavailable(HttpServletRequest request) {
        return answer(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> internalError(Exception ex, HttpServletRequest request) {
        LOGGER.error("Unhandled exception while handling {}", request.getRequestURI(), ex);
        return answer(ProblemType.INTERNAL_ERROR, "An unexpected error occurred", request);
    }

    private ResponseEntity<Map<String, Object>> answer(ProblemType type, String detail, HttpServletRequest request) {
        String operation = operations.resolve(request);
        if (operation != null) {
            metrics.refused(operation, String.valueOf(type.status()), type.suffix());
        }
        return ResponseEntity.status(type.status())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problems.body(type, detail));
    }

    private static boolean isPathParameter(String name) {
        return "participantId".equals(name) || "offboardingId".equals(name) || "requestId".equals(name);
    }
}
