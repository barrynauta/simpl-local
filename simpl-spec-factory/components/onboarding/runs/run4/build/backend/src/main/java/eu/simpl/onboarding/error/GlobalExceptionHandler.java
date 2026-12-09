package eu.simpl.onboarding.error;

import eu.simpl.onboarding.logging.TraceContext;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * One error format (D4 settled): application/problem+json with type, title, status, detail, instance
 * and traceId. Never a stack trace, class name, SQL or an upstream body (threat model I1).
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public static ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail, String title,
                                                        String instance) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        decorate(pd, status.value(), instance);
        if (title != null) {
            pd.setTitle(title);
        }
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(pd);
    }

    private static void decorate(ProblemDetail pd, int status, String instance) {
        String type = ProblemTypes.typeFor(status);
        if (type != null) {
            pd.setType(URI.create(type));
            pd.setTitle(ProblemTypes.titleFor(status));
        }
        if (instance != null) {
            try {
                pd.setInstance(URI.create(instance));
            } catch (IllegalArgumentException e) {
                pd.setInstance(null);
            }
        }
        String traceId = TraceContext.currentTraceId();
        if (traceId != null) {
            pd.setProperty("traceId", traceId);
        }
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> api(ApiException e, HttpServletRequest req) {
        return problem(e.status(), e.getMessage(), e.title(), req.getRequestURI());
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class,
            org.hibernate.exception.JDBCConnectionException.class})
    public ResponseEntity<ProblemDetail> storeDown(Exception e, HttpServletRequest req) {
        LOG.error("Store unavailable: {}", e.getClass().getSimpleName(), e);
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "The data store is not available", null,
                req.getRequestURI());
    }

    @ExceptionHandler({ObjectOptimisticLockingFailureException.class, PessimisticLockingFailureException.class})
    public ResponseEntity<ProblemDetail> lost(Exception e, HttpServletRequest req) {
        return problem(HttpStatus.CONFLICT, "The onboarding request was changed at the same time; try again",
                null, req.getRequestURI());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> integrity(DataIntegrityViolationException e, HttpServletRequest req) {
        LOG.warn("Integrity violation on {}", req.getRequestURI());
        return problem(HttpStatus.CONFLICT, "The resource conflicts with existing data", null,
                req.getRequestURI());
    }

    /** Tomcat rejects a malformed query string (for example a part without a name) on first access. */
    @ExceptionHandler(org.apache.tomcat.util.http.InvalidParameterException.class)
    public ResponseEntity<ProblemDetail> badQuery(Exception e, HttpServletRequest req) {
        return problem(HttpStatus.BAD_REQUEST, "The query string is not valid", null, req.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> other(Exception e, HttpServletRequest req) {
        if (isStoreFailure(e)) {
            return storeDown(e, req);
        }
        LOG.error("Unexpected error on {} {}", req.getMethod(), req.getRequestURI(), e);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", null,
                req.getRequestURI());
    }

    static boolean isStoreFailure(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof java.net.ConnectException || t instanceof java.net.UnknownHostException
                    || t instanceof org.hibernate.exception.JDBCConnectionException
                    || t instanceof CannotCreateTransactionException
                    || t instanceof DataAccessResourceFailureException
                    || (t instanceof java.sql.SQLException s && s.getSQLState() != null
                    && s.getSQLState().startsWith("08"))) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        ProblemDetail pd = body instanceof ProblemDetail p ? p
                : ProblemDetail.forStatusAndDetail(statusCode, "Invalid request");
        String instance = request instanceof ServletWebRequest swr ? swr.getRequest().getRequestURI() : null;
        int status = statusCode.value();
        if (status != 405 && status != 406) {
            decorate(pd, status, instance);
            if (status == 400) {
                pd.setDetail(safeDetail(ex));
            }
        }
        HttpHeaders h = headers == null ? new HttpHeaders() : headers;
        return super.handleExceptionInternal(ex, pd, h, statusCode, request);
    }

    private static String safeDetail(Exception ex) {
        if (ex instanceof org.springframework.http.converter.HttpMessageNotReadableException) {
            String m = ex.getMessage() == null ? "" : ex.getMessage();
            if (m.startsWith("Required request body is missing")) {
                return "The request body is required";
            }
            return "The request body is malformed or has a wrong field type";
        }
        if (ex instanceof org.springframework.beans.TypeMismatchException tm) {
            String name = tm.getPropertyName() == null ? "parameter" : tm.getPropertyName();
            return "Invalid value for " + name;
        }
        if (ex instanceof org.springframework.web.bind.MissingServletRequestParameterException mp) {
            return "Missing required parameter " + mp.getParameterName();
        }
        return "Invalid input data";
    }
}
