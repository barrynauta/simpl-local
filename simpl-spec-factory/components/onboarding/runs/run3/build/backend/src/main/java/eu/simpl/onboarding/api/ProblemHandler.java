package eu.simpl.onboarding.api;

import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.ProblemType;
import eu.simpl.onboarding.web.ProblemWriter;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.ConnectException;
import java.sql.SQLTransientConnectionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Turns every exception into the one problem format of D4; never a stack trace, class name or SQL. */
@RestControllerAdvice
public class ProblemHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ProblemHandler.class);

    @ExceptionHandler(ApiException.class)
    public void api(ApiException e, HttpServletResponse response) throws IOException {
        if (e.type().status() >= 500) {
            LOG.warn("{}: {}", e.type().title(), e.getMessage());
        }
        ProblemWriter.write(response, e.type(), e.getMessage());
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public void duplicate(DuplicateKeyException e, HttpServletResponse response) throws IOException {
        ProblemWriter.write(response, ProblemType.DUPLICATE_RESOURCE, "The resource already exists");
    }

    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MissingServletRequestParameterException.class,
        MethodArgumentTypeMismatchException.class
    })
    public void badRequest(Exception e, HttpServletResponse response) throws IOException {
        ProblemWriter.write(response, ProblemType.INVALID_INPUT, "The request is malformed");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public void mediaType(Exception e, HttpServletResponse response) throws IOException {
        ProblemWriter.write(response, ProblemType.UNSUPPORTED_MEDIA_TYPE, "The body must be sent as application/json");
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public void notAcceptable(Exception e, HttpServletResponse response) throws IOException {
        ProblemWriter.write(response, ProblemType.NOT_ACCEPTABLE, "The response can only be application/json");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public void method(HttpRequestMethodNotSupportedException e, HttpServletResponse response) throws IOException {
        if (e.getSupportedHttpMethods() != null) {
            response.setHeader(
                    "Allow",
                    String.join(
                            ", ",
                            e.getSupportedHttpMethods().stream()
                                    .map(Object::toString)
                                    .toList()));
        }
        ProblemWriter.write(response, ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this resource");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public void notFound(Exception e, HttpServletResponse response) throws IOException {
        ProblemWriter.write(response, ProblemType.RESOURCE_NOT_FOUND, "No resource exists at this path");
    }

    @ExceptionHandler(Exception.class)
    public void other(Exception e, HttpServletResponse response) throws IOException {
        if (storeDown(e)) {
            LOG.warn("The store is unavailable: {}", e.getClass().getSimpleName());
            ProblemWriter.write(response, ProblemType.DEPENDENCY_UNAVAILABLE, "The store is unavailable");
            return;
        }
        LOG.error("Unexpected error", e);
        ProblemWriter.write(response, ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
    }

    /** D55: an unreachable PostgreSQL answers 503, never 500. */
    static boolean storeDown(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof CannotGetJdbcConnectionException
                    || t instanceof CannotCreateTransactionException
                    || t instanceof DataAccessResourceFailureException
                    || t instanceof QueryTimeoutException
                    || t instanceof TransientDataAccessResourceException
                    || t instanceof SQLTransientConnectionException
                    || t instanceof ConnectException) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }
}
