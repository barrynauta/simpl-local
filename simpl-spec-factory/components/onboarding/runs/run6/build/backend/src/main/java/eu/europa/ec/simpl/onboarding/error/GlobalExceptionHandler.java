package eu.europa.ec.simpl.onboarding.error;

import java.sql.SQLException;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * One exception strategy for the whole component (CODE-34 to CODE-36): business errors keep their text, framework
 * input errors become 400, every way the store can fail becomes 503 (REG-006 of Off-boarding), anything else 500
 * without internals (OWT-A02, BLG-err-sanit). 405, 406 and 415 stay Spring's own answers (D62).
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final Set<Integer> SPRING_DEFAULT = Set.of(405, 406, 415);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApi(ApiException e) {
        return respond(Problems.of(e));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return respond(Problems.of(
                ProblemType.BAD_REQUEST,
                400,
                "Invalid parameter",
                "Invalid value for parameter '" + e.getName() + "'"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(IllegalArgumentException e) {
        LOG.debug("Invalid input", e);
        return respond(Problems.of(ProblemType.BAD_REQUEST, 400, "Bad Request", "Invalid input"));
    }

    /** A malformed multipart request (for example no boundary) is the client's fault, not the server's. */
    @ExceptionHandler(org.springframework.web.multipart.MultipartException.class)
    public ResponseEntity<ProblemDetail> handleMultipart(org.springframework.web.multipart.MultipartException e) {
        LOG.debug("Malformed multipart request", e);
        return respond(Problems.of(ProblemType.BAD_REQUEST, 400, "Bad Request", "Malformed multipart request"));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ProblemDetail> handleOptimisticLock(OptimisticLockingFailureException e) {
        LOG.info("Concurrent change refused: {}", e.getClass().getSimpleName());
        return respond(Problems.of(
                ProblemType.CONFLICT, 409, "Conflict", "The resource was changed by another request, try again"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleIntegrity(DataIntegrityViolationException e) {
        String state = sqlState(e);
        if (state != null && state.startsWith("23")) {
            LOG.info("Integrity violation {}", state);
            return respond(
                    Problems.of(ProblemType.CONFLICT, 409, "Conflict", "The resource already exists or is in use"));
        }
        if (state != null && state.startsWith("22")) {
            LOG.info("Invalid data refused by the store {}", state);
            return respond(Problems.of(ProblemType.BAD_REQUEST, 400, "Bad Request", "Invalid input"));
        }
        return storeDown(e);
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class, SQLException.class})
    public ResponseEntity<ProblemDetail> handleStore(Exception e) {
        return storeDown(e);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleAny(Exception e) {
        if (isStoreFailure(e)) {
            return storeDown(e);
        }
        LOG.error("Unexpected error", e);
        return respond(Problems.of(
                ProblemType.INTERNAL_SERVER_ERROR, 500, "Internal Server Error", "An unexpected error occurred"));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ProblemDetail problem = body instanceof ProblemDetail p ? p : ProblemDetail.forStatus(statusCode);
        if (!SPRING_DEFAULT.contains(statusCode.value())) {
            ProblemType type = ProblemType.forStatus(statusCode.value());
            ProblemDetail ours = Problems.of(type, statusCode.value(), type.defaultTitle(), safeDetail(problem));
            ours.setProperties(null);
            Problems.decorate(ours);
            problem = ours;
        } else {
            Problems.decorate(problem);
        }
        HttpHeaders h = new HttpHeaders();
        h.putAll(headers);
        h.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        return new ResponseEntity<>(problem, h, statusCode);
    }

    private static String safeDetail(ProblemDetail p) {
        String d = p.getDetail();
        if (d == null) {
            return "Invalid request";
        }
        // Spring's own details never carry stack traces, but cut long parser messages that echo input.
        return d.length() > 200 ? d.substring(0, 200) : d;
    }

    private ResponseEntity<ProblemDetail> storeDown(Exception e) {
        LOG.error("Store not available: {}", e.getClass().getName(), e);
        return respond(Problems.of(
                ProblemType.SERVICE_UNAVAILABLE, 503, "Service Unavailable", "The data store is not available"));
    }

    static boolean isStoreFailure(Throwable e) {
        Throwable t = e;
        int depth = 0;
        while (t != null && depth++ < 20) {
            if (t instanceof DataAccessException
                    || t instanceof TransactionException
                    || t instanceof SQLException
                    || t.getClass().getName().startsWith("org.hibernate.exception")
                    || t.getClass().getName().equals("jakarta.persistence.PersistenceException")) {
                return true;
            }
            t = t.getCause();
        }
        return false;
    }

    private static String sqlState(Throwable e) {
        Throwable t = e;
        int depth = 0;
        while (t != null && depth++ < 20) {
            if (t instanceof SQLException s && s.getSQLState() != null) {
                return s.getSQLState();
            }
            t = t.getCause();
        }
        return null;
    }

    static ResponseEntity<ProblemDetail> respond(ProblemDetail p) {
        return ResponseEntity.status(p.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(p);
    }
}
