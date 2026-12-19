package eu.simpl.contract.common.web;

import eu.simpl.contract.common.outbound.DependencyException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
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

/** Maps every exception to one problem response (D27). Problems are written directly, so Accept never hides them. */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final ProblemWriter writer;

    public GlobalExceptionHandler(ProblemWriter writer) {
        this.writer = writer;
    }

    @ExceptionHandler(ApiException.class)
    public void api(ApiException e, HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        writer.write(rq, rs, e.type(), e.getMessage(), e.errors());
    }

    @ExceptionHandler(DependencyException.class)
    public void dependency(DependencyException e, HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        LOG.atError()
                .addKeyValue("neighbour", e.neighbour())
                .addKeyValue("failure", e.kind().name())
                .log("dependency call failed");
        writer.write(rq, rs, ProblemType.INTERNAL_SERVER_ERROR, e.publicDetail(), List.of());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public void unreadable(HttpMessageNotReadableException e, HttpServletRequest rq, HttpServletResponse rs)
            throws IOException {
        if (causedByTooLarge(e)) {
            writer.write(rq, rs, ProblemType.PAYLOAD_TOO_LARGE, Messages.TOO_LARGE, List.of());
            return;
        }
        writer.write(
                rq,
                rs,
                ProblemType.BAD_REQUEST,
                Messages.VALIDATION,
                List.of(new FieldError("body", "The request body is missing or is not valid JSON.")));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public void tooLarge(HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        writer.write(rq, rs, ProblemType.PAYLOAD_TOO_LARGE, Messages.TOO_LARGE, List.of());
    }

    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    public void multipart(Exception e, HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        if (causedByTooLarge(e)) {
            tooLarge(rq, rs);
            return;
        }
        writer.write(
                rq,
                rs,
                ProblemType.BAD_REQUEST,
                Messages.VALIDATION,
                List.of(new FieldError("file", "A non-empty part 'file' is required.")));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public void mediaType(HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        writer.write(rq, rs, ProblemType.UNSUPPORTED_MEDIA_TYPE, Messages.MEDIA_TYPE, List.of());
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public void notAcceptable(HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        writer.write(rq, rs, ProblemType.NOT_ACCEPTABLE, Messages.NOT_ACCEPTABLE, List.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public void method(HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        writer.write(rq, rs, ProblemType.METHOD_NOT_ALLOWED, Messages.METHOD, List.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public void noResource(HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        writer.write(rq, rs, ProblemType.NOT_FOUND, Messages.NO_PATH, List.of());
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public void parameter(HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        writer.write(
                rq,
                rs,
                ProblemType.BAD_REQUEST,
                Messages.VALIDATION,
                List.of(new FieldError("query", "A parameter is missing or has a wrong type.")));
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    public void store(Exception e, HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        LOG.atError().addKeyValue("exception", e.getClass().getSimpleName()).log("store failure");
        writer.write(rq, rs, ProblemType.INTERNAL_SERVER_ERROR, Messages.STORE, List.of());
    }

    @ExceptionHandler(Exception.class)
    public void any(Exception e, HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        if (causedByTooLarge(e)) {
            tooLarge(rq, rs);
            return;
        }
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        LOG.atError()
                .addKeyValue("exception", e.getClass().getSimpleName())
                .addKeyValue("rootCause", root.getClass().getSimpleName())
                .log("unexpected failure");
        String detail = isStore(e) ? Messages.STORE : Messages.INTERNAL;
        writer.write(rq, rs, ProblemType.INTERNAL_SERVER_ERROR, detail, List.of());
    }

    static boolean causedByTooLarge(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof PayloadTooLargeException || t instanceof MaxUploadSizeExceededException) {
                return true;
            }
            if (t.getCause() == t) {
                return false;
            }
        }
        return false;
    }

    static boolean isStore(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof DataAccessException
                    || t instanceof TransactionException
                    || t instanceof java.sql.SQLException) {
                return true;
            }
            if (t.getCause() == t) {
                return false;
            }
        }
        return false;
    }
}
