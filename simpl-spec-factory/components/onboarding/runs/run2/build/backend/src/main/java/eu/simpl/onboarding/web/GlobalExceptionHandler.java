package eu.simpl.onboarding.web;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.sql.SQLTransientConnectionException;
import org.hibernate.exception.JDBCConnectionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Maps every failure to the D4 problem format. No stack trace, class name, SQL or upstream body reaches the client.
 * A store outage answers 503 dependencyUnavailable (D55).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ProblemWriter problems;

    public GlobalExceptionHandler(ProblemWriter problems) {
        this.problems = problems;
    }

    @ExceptionHandler(ApiException.class)
    public void api(ApiException e, HttpServletResponse response) throws IOException {
        problems.write(response, e.type(), e.detail());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public void unreadable(HttpMessageNotReadableException e, HttpServletResponse response) throws IOException {
        if (hasCause(e, RequestChecksFilter.BodyTooLargeException.class)) {
            problems.write(response, ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
            return;
        }
        problems.write(response, ProblemType.INVALID_INPUT, "The request body is missing or is not valid JSON");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public void typeMismatch(MethodArgumentTypeMismatchException e, HttpServletResponse response)
            throws IOException {
        problems.write(response, ProblemType.INVALID_INPUT, "Parameter '" + e.getName() + "' has an invalid value");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public void missingParameter(MissingServletRequestParameterException e, HttpServletResponse response)
            throws IOException {
        problems.write(response, ProblemType.INVALID_INPUT, "Parameter '" + e.getParameterName() + "' is required");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public void unsupported(HttpServletResponse response) throws IOException {
        problems.write(response, ProblemType.UNSUPPORTED_MEDIA_TYPE,
                "The request body must have Content-Type application/json");
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public void notAcceptable(HttpServletResponse response) throws IOException {
        problems.write(response, ProblemType.NOT_ACCEPTABLE,
                "The response is available as application/json or application/problem+json only");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public void method(HttpRequestMethodNotSupportedException e, HttpServletResponse response) throws IOException {
        if (e.getSupportedHttpMethods() != null) {
            response.setHeader("Allow", String.join(", ", e.getSupportedHttpMethods().stream()
                    .map(Object::toString).toList()));
        }
        problems.write(response, ProblemType.METHOD_NOT_ALLOWED, "Method not allowed on this path");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public void noResource(HttpServletResponse response) throws IOException {
        problems.write(response, ProblemType.RESOURCE_NOT_FOUND, "No resource exists at this path");
    }

    @ExceptionHandler({ObjectOptimisticLockingFailureException.class, OptimisticLockingFailureException.class})
    public void optimistic(HttpServletResponse response) throws IOException {
        problems.write(response, ProblemType.INVALID_STATE,
                "The onboarding request was changed concurrently; reload and try again");
    }

    @ExceptionHandler(Exception.class)
    public void other(Exception e, HttpServletResponse response) throws IOException {
        if (isStoreDown(e)) {
            LOG.warn("store unavailable: {}", e.getClass().getSimpleName());
            problems.write(response, ProblemType.DEPENDENCY_UNAVAILABLE, "The data store is not available");
            return;
        }
        LOG.error("unexpected error", e);
        problems.write(response, ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
    }

    /** True when the failure comes from an unreachable database (D55). */
    public static boolean isStoreDown(Throwable e) {
        return hasCause(e, CannotCreateTransactionException.class)
                || hasCause(e, DataAccessResourceFailureException.class)
                || hasCause(e, JDBCConnectionException.class)
                || hasCause(e, SQLTransientConnectionException.class)
                || hasCause(e, QueryTimeoutException.class)
                || (hasCause(e, org.springframework.jdbc.CannotGetJdbcConnectionException.class))
                || (hasCause(e, ConnectException.class) && !hasCause(e, ApiException.class))
                || (hasCause(e, UnknownHostException.class) && !hasCause(e, ApiException.class))
                || (hasCause(e, SocketTimeoutException.class) && hasCause(e, java.sql.SQLException.class));
    }

    static boolean hasCause(Throwable e, Class<? extends Throwable> type) {
        Throwable t = e;
        int depth = 0;
        while (t != null && depth++ < 20) {
            if (type.isInstance(t)) {
                return true;
            }
            t = t.getCause();
        }
        return false;
    }
}
