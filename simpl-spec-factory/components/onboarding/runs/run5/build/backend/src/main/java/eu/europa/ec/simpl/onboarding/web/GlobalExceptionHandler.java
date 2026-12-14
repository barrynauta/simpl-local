package eu.europa.ec.simpl.onboarding.web;

import eu.europa.ec.simpl.onboarding.client.DependencyException;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.net.URI;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.lang.Nullable;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * The one exception strategy of the component (CODE-34 to CODE-36): every error answer is an RFC 9457 problem with
 * media type application/problem+json, type {@code urn:problem-type:simpl:<name>}, the message in detail, a random
 * instance URN and the trace id. No stack trace, class name, SQL or upstream body is returned (OWT-A02, BLG-err-sanit).
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ObjectProvider<Tracer> tracer;

    public GlobalExceptionHandler(ObjectProvider<Tracer> tracer) {
        this.tracer = tracer;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApi(ApiException ex, WebRequest request) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
        if (ex.isMessageAsTitle()) {
            body.setTitle(ex.getMessage());
        }
        if (ex.getStatus().is5xxServerError()) {
            LOG.warn("Request failed with {}: {}", ex.getStatus().value(), ex.getMessage());
        }
        return createResponseEntity(body, new HttpHeaders(), ex.getStatus(), request);
    }

    @ExceptionHandler(DependencyException.class)
    public ResponseEntity<Object> handleDependency(DependencyException ex, WebRequest request) {
        LOG.warn(
                "Dependency {} failed with status {}",
                ex.getDependency(),
                ex.getStatus().value(),
                ex);
        ProblemDetail body = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
        return createResponseEntity(body, new HttpHeaders(), ex.getStatus(), request);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Object> handleConcurrentChange(OptimisticLockingFailureException ex, WebRequest request) {
        LOG.info("Concurrent change detected", ex);
        ProblemDetail body = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "The resource was changed by another request, please retry");
        return createResponseEntity(body, new HttpHeaders(), HttpStatus.CONFLICT, request);
    }

    @ExceptionHandler({
        CannotCreateTransactionException.class,
        CannotGetJdbcConnectionException.class,
        DataAccessResourceFailureException.class
    })
    public ResponseEntity<Object> handleStoreDown(Exception ex, WebRequest request) {
        LOG.error("The store is unreachable", ex);
        ProblemDetail body = ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE, "The service is temporarily unavailable");
        return createResponseEntity(body, new HttpHeaders(), HttpStatus.SERVICE_UNAVAILABLE, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        if (isStoreFailure(ex)) {
            return handleStoreDown(ex, request);
        }
        LOG.error("Unexpected error", ex);
        ProblemDetail body =
                ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
        return createResponseEntity(body, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    private static boolean isStoreFailure(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof java.sql.SQLTransientConnectionException
                    || cause instanceof java.net.ConnectException
                    || cause instanceof CannotCreateTransactionException) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(
            @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem) {
            decorate(problem, statusCode);
            headers.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        }
        return super.createResponseEntity(body, headers, statusCode, request);
    }

    private void decorate(ProblemDetail problem, HttpStatusCode statusCode) {
        URI type = ProblemTypes.typeFor(statusCode);
        if (type != null) {
            problem.setType(type);
        }
        if (problem.getTitle() == null) {
            problem.setTitle(ProblemTypes.titleFor(statusCode));
        }
        if (problem.getDetail() == null) {
            problem.setDetail(ProblemTypes.titleFor(statusCode));
        }
        problem.setInstance(URI.create("urn:uuid:" + UUID.randomUUID()));
        String traceId = currentTraceId();
        if (traceId != null) {
            problem.setProperty("traceId", traceId);
        }
    }

    private String currentTraceId() {
        Tracer current = tracer.getIfAvailable();
        if (current == null) {
            return null;
        }
        Span span = current.currentSpan();
        return span == null ? null : span.context().traceId();
    }
}
