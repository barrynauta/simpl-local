package eu.simpl.contract.common.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * One exception strategy for both services (CODE-34 to CODE-36): every failure becomes the problem
 * answer of D27. Store and transaction failures and anything unexpected give 500 with a fixed
 * sentence; nothing internal reaches the caller.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    public static final String SERVER_ERROR_DETAIL =
            "The request could not be completed. Quote the correlationId when you report it.";

    private final ProblemResponder problems;

    public GlobalExceptionHandler(ProblemResponder problems) {
        this.problems = problems;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<byte[]> api(ApiException e, HttpServletRequest request) {
        return problems.entity(request, e);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<byte[]> unreadable(HttpMessageNotReadableException e, HttpServletRequest request) {
        if (hasCause(e, PayloadTooLargeException.class)) {
            return problems.entity(request, GateFilter.tooLarge());
        }
        return problems.entity(
                request, ApiException.badRequest("body", "The request body is missing or is not valid JSON"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<byte[]> uploadTooLarge(MaxUploadSizeExceededException e, HttpServletRequest request) {
        return problems.entity(request, GateFilter.tooLarge());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<byte[]> missingPart(MissingServletRequestPartException e, HttpServletRequest request) {
        return problems.entity(request, ApiException.badRequest(e.getRequestPartName(), "is required"));
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<byte[]> multipart(MultipartException e, HttpServletRequest request) {
        if (hasCause(e, PayloadTooLargeException.class) || hasCauseNamed(e, "SizeLimitExceededException")) {
            return problems.entity(request, GateFilter.tooLarge());
        }
        return problems.entity(request, ApiException.badRequest("body", "The multipart body cannot be read"));
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<byte[]> parameter(Exception e, HttpServletRequest request) {
        return problems.entity(request, ApiException.badRequest("query", "A parameter is missing or invalid"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<byte[]> mediaType(HttpMediaTypeNotSupportedException e, HttpServletRequest request) {
        return problems.entity(
                request,
                new ApiException(ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request Content-Type is not supported"));
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<byte[]> notAcceptable(HttpMediaTypeNotAcceptableException e, HttpServletRequest request) {
        return problems.entity(
                request, new ApiException(ProblemType.NOT_ACCEPTABLE, "The requested media type is not available"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<byte[]> method(HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
        String allow = e.getSupportedMethods() == null ? "" : String.join(", ", e.getSupportedMethods());
        return problems.entity(
                request,
                new ApiException(
                        ProblemType.METHOD_NOT_ALLOWED, "Method not allowed", List.of(), Map.of("Allow", allow)));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<byte[]> noResource(NoResourceFoundException e, HttpServletRequest request) {
        return problems.entity(request, ApiException.notFound("No operation exists at this path"));
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    public ResponseEntity<byte[]> store(RuntimeException e, HttpServletRequest request) {
        ApiException problem = ApiException.serverError(SERVER_ERROR_DETAIL);
        return problems.entity(request, problem, e);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<byte[]> unexpected(Exception e, HttpServletRequest request) {
        if (hasCause(e, PayloadTooLargeException.class)) {
            return problems.entity(request, GateFilter.tooLarge());
        }
        if (hasCauseNamed(e, "InvalidParameterException")) {
            // Tomcat refuses a malformed query string (for example "?=x") while the parameters are read
            return problems.entity(request, ApiException.badRequest("query", "The query string is not valid"));
        }
        ApiException problem = ApiException.serverError(SERVER_ERROR_DETAIL);
        return problems.entity(request, problem, e);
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
