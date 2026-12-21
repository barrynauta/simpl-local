package eu.simpl.contract.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Maps every exception to one problem answer (D27); unknown failures become 500 without internals. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private final ProblemWriter writer;

    public GlobalExceptionHandler(ProblemWriter writer) {
        this.writer = writer;
    }

    @ExceptionHandler(ApiException.class)
    public void api(ApiException ex, HttpServletRequest req, HttpServletResponse res) throws IOException {
        writer.write(ex, req, res);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public void method(HttpRequestMethodNotSupportedException ex, HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        if (ex.getSupportedHttpMethods() != null) {
            res.setHeader(
                    HttpHeaders.ALLOW,
                    String.join(
                            ", ",
                            ex.getSupportedHttpMethods().stream()
                                    .map(Object::toString)
                                    .toList()));
        }
        writer.write(new ApiException(ErrorCode.METHOD_NOT_ALLOWED, "Method not allowed"), req, res);
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public void noResource(Exception ex, HttpServletRequest req, HttpServletResponse res) throws IOException {
        writer.write(ApiException.notFound("Resource"), req, res);
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public void notAcceptable(Exception ex, HttpServletRequest req, HttpServletResponse res) throws IOException {
        writer.write(new ApiException(ErrorCode.NOT_ACCEPTABLE, "The requested media type is not supported"), req, res);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public void notSupported(Exception ex, HttpServletRequest req, HttpServletResponse res) throws IOException {
        writer.write(MediaTypeInterceptor.unsupported(), req, res);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public void tooLarge(Exception ex, HttpServletRequest req, HttpServletResponse res) throws IOException {
        writer.write(MediaTypeInterceptor.tooLarge(), req, res);
    }

    @ExceptionHandler(MultipartException.class)
    public void multipart(MultipartException ex, HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (isSizeProblem(ex)) {
            writer.write(MediaTypeInterceptor.tooLarge(), req, res);
        } else {
            writer.write(ApiException.badRequest("file", "The multipart body could not be read"), req, res);
        }
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public void missingParam(
            MissingServletRequestParameterException ex, HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        writer.write(ApiException.badRequest(ex.getParameterName(), "is required"), req, res);
    }

    @ExceptionHandler(Exception.class)
    public void any(Exception ex, HttpServletRequest req, HttpServletResponse res) throws IOException {
        writer.write(ApiException.serverError(ApiException.SERVER_ERROR_DETAIL, ex), req, res);
    }

    static boolean isSizeProblem(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            String name = t.getClass().getSimpleName();
            if (name.contains("SizeLimitExceeded") || name.contains("SizeException")) {
                return true;
            }
        }
        return false;
    }
}
