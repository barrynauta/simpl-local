package eu.simpl.onboarding.common;

import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.security.CurrentUser;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import org.hibernate.exception.JDBCConnectionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Maps every error to one RFC 9457 problem (decision D4). Detail texts never carry a stack trace, a class name, SQL
 * or an upstream body. Unexpected errors are logged with their stack trace and answer 500 internalError.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final BusinessLog businessLog;

    public GlobalExceptionHandler(BusinessLog businessLog) {
        this.businessLog = businessLog;
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ProblemBody> handleApi(ApiException e) {
        if (e.type() == ProblemType.ACCESS_DENIED || e.type() == ProblemType.FEATURE_DISABLED) {
            logDenied(e.type());
        }
        if (e.type().status().is5xxServerError()) {
            LOG.warn("Request failed: {}", e.getMessage(), e.getCause());
        }
        return ProblemResponses.entity(e.type(), e.getMessage());
    }

    private void logDenied(ProblemType type) {
        String username = null;
        try {
            username = CurrentUser.get().username();
        } catch (IllegalStateException ignored) {
            // no token in context: the line is written without a user name
            username = null;
        }
        businessLog
                .entry(BusinessLog.ACCESS_DENIED, BusinessLog.Actor.user(username))
                .with("httpStatus", type.status().value())
                .with("problemType", type.uri())
                .log();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemBody> handleInvalidBody(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::describe)
                .sorted()
                .collect(Collectors.joining("; "));
        return ProblemResponses.entity(ProblemType.INVALID_INPUT, detail.isEmpty() ? "Invalid request body" : detail);
    }

    private static String describe(FieldError error) {
        return "'" + error.getField() + "' " + error.getDefaultMessage();
    }

    @ExceptionHandler({
        HandlerMethodValidationException.class,
        ConstraintViolationException.class,
        MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class,
        ServletRequestBindingException.class,
        org.apache.tomcat.util.http.InvalidParameterException.class
    })
    ResponseEntity<ProblemBody> handleInvalidParameter(Exception e) {
        return ProblemResponses.entity(ProblemType.INVALID_INPUT, "A path or query parameter is missing or invalid");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ProblemBody> handleUnreadable(HttpMessageNotReadableException e) {
        if (hasCause(e, PayloadTooLargeException.class)) {
            return ProblemResponses.entity(ProblemType.PAYLOAD_TOO_LARGE, "The request body is larger than the limit");
        }
        return ProblemResponses.entity(
                ProblemType.INVALID_INPUT,
                "The request body is missing, is not valid JSON or does not match the schema");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ProblemBody> handleMediaType(HttpMediaTypeNotSupportedException e) {
        return ProblemResponses.entity(ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json");
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    ResponseEntity<ProblemBody> handleNotAcceptable(HttpMediaTypeNotAcceptableException e) {
        return ProblemResponses.entity(
                ProblemType.NOT_ACCEPTABLE, "The API answers only application/json or application/problem+json");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ProblemBody> handleMethod(HttpRequestMethodNotSupportedException e) {
        HttpHeaders headers = new HttpHeaders();
        if (e.getSupportedHttpMethods() != null) {
            headers.setAllow(e.getSupportedHttpMethods());
        }
        return ProblemResponses.entity(
                ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this resource", headers);
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    ResponseEntity<ProblemBody> handleNoRoute(Exception e) {
        return ProblemResponses.entity(ProblemType.RESOURCE_NOT_FOUND, "The resource does not exist");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<ProblemBody> handleConcurrentChange(OptimisticLockingFailureException e) {
        return ProblemResponses.entity(
                ProblemType.INVALID_STATE, "The resource was changed at the same time, try again");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemBody> handleIntegrity(DataIntegrityViolationException e) {
        LOG.info(
                "Data integrity conflict: {}",
                e.getMostSpecificCause().getClass().getSimpleName());
        return ProblemResponses.entity(ProblemType.DUPLICATE_RESOURCE, "The change conflicts with existing data");
    }

    @ExceptionHandler({
        CannotCreateTransactionException.class,
        DataAccessResourceFailureException.class,
        TransientDataAccessResourceException.class,
        QueryTimeoutException.class,
        JDBCConnectionException.class
    })
    ResponseEntity<ProblemBody> handleStoreDown(Exception e) {
        LOG.error("The store is not reachable", e);
        return ProblemResponses.entity(ProblemType.DEPENDENCY_UNAVAILABLE, "The data store is not available");
    }

    @ExceptionHandler(JpaSystemException.class)
    ResponseEntity<ProblemBody> handleJpa(JpaSystemException e) {
        if (hasCause(e, JDBCConnectionException.class)
                || hasCause(e, java.sql.SQLTransientConnectionException.class)
                || isConnectionLoss(e)) {
            return handleStoreDown(e);
        }
        return handleUnexpected(e);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemBody> handleUnexpected(Exception e) {
        if (hasCause(e, java.sql.SQLTransientConnectionException.class)
                || hasCause(e, java.net.ConnectException.class)) {
            return handleStoreDown(e);
        }
        LOG.error("Unexpected error", e);
        return ProblemResponses.entity(ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
    }

    /**
     * Tells whether a failure is a lost database connection: SQL state class 08 (connection exception) or 57P
     * (operator intervention, for example the server shutting down).
     *
     * @param e the failure
     * @return true when the store went away during the call
     */
    static boolean isConnectionLoss(Throwable e) {
        Throwable current = e;
        for (int depth = 0; current != null && depth < 20; depth++) {
            if (current instanceof java.sql.SQLException sql && sql.getSQLState() != null) {
                String state = sql.getSQLState();
                if (state.startsWith("08") || state.startsWith("57P")) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }

    static boolean hasCause(Throwable e, Class<? extends Throwable> type) {
        Throwable current = e;
        int depth = 0;
        while (current != null && depth < 20) {
            if (type.isInstance(current)) {
                return true;
            }
            current = current.getCause();
            depth++;
        }
        return false;
    }
}
