package eu.simpl.contract.common;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** One handling of every exception (CODE-34 to CODE-36, D27): a problem answer, never internals. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    public static final String INTERNAL_DETAIL = "An internal error occurred; quote the correlationId";
    public static final String STORE_DETAIL = "The data store is unavailable";

    private final ProblemWriter problems;

    public GlobalExceptionHandler(ProblemWriter problems) {
        this.problems = problems;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<byte[]> api(ApiException e, HttpServletRequest request) {
        return problems.entity(request, e, e.getCause());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<byte[]> unreadable(HttpMessageNotReadableException e, HttpServletRequest request) {
        if (hasCause(e, PayloadTooLargeException.class)) {
            return problems.entity(request, tooLarge(), null);
        }
        return problems.entity(
                request,
                ApiException.badRequest(
                        "The request body is not valid JSON", List.of(new FieldError("body", "Not valid JSON"))),
                null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<byte[]> uploadTooLarge(MaxUploadSizeExceededException e, HttpServletRequest request) {
        return problems.entity(request, tooLarge(), null);
    }

    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    public ResponseEntity<byte[]> multipart(Exception e, HttpServletRequest request) {
        if (hasCause(e, PayloadTooLargeException.class) || hasCauseNamed(e, "SizeLimitExceededException")) {
            return problems.entity(request, tooLarge(), null);
        }
        return problems.entity(request, ApiException.badRequest("file", "A multipart part 'file' is required"), null);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<byte[]> unsupported(HttpMediaTypeNotSupportedException e, HttpServletRequest request) {
        return problems.entity(
                request, new ApiException(ProblemType.UNSUPPORTED_MEDIA_TYPE, "Unsupported Content-Type"), null);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<byte[]> notAcceptable(HttpMediaTypeNotAcceptableException e, HttpServletRequest request) {
        return problems.entity(
                request, new ApiException(ProblemType.NOT_ACCEPTABLE, "Media type not acceptable"), null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<byte[]> method(HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
        String allow = e.getSupportedMethods() == null ? "" : String.join(", ", e.getSupportedMethods());
        return problems.entity(
                request,
                new ApiException(
                        ProblemType.METHOD_NOT_ALLOWED,
                        "Method not allowed",
                        List.of(),
                        Map.of(HttpHeaders.ALLOW, allow)),
                null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<byte[]> noResource(NoResourceFoundException e, HttpServletRequest request) {
        return problems.entity(request, ApiException.notFound("No resource at this path"), null);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, ServletRequestBindingException.class})
    public ResponseEntity<byte[]> binding(Exception e, HttpServletRequest request) {
        return problems.entity(request, ApiException.badRequest("request", "Invalid request parameter"), null);
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    public ResponseEntity<byte[]> store(RuntimeException e, HttpServletRequest request) {
        return problems.entity(request, ApiException.internal(STORE_DETAIL), e);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<byte[]> other(Exception e, HttpServletRequest request) {
        if (hasCause(e, PayloadTooLargeException.class)) {
            return problems.entity(request, tooLarge(), null);
        }
        return problems.entity(request, ApiException.internal(INTERNAL_DETAIL), e);
    }

    private static ApiException tooLarge() {
        return new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "Request body too large");
    }

    static boolean hasCause(Throwable e, Class<? extends Throwable> type) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (type.isInstance(t)) {
                return true;
            }
        }
        return false;
    }

    static boolean hasCauseNamed(Throwable e, String simpleName) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t.getClass().getSimpleName().contains(simpleName)) {
                return true;
            }
        }
        return false;
    }
}
