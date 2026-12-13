package eu.europa.ec.simpl.schemamanager.api;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.ProblemType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * One exception strategy for the whole component (CODE-34 to CODE-36): every exception becomes a
 * problem answer of the contract. Ordered from specific to general (CODE-40).
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final ProblemWriter writer;

    public ApiExceptionHandler(ProblemWriter writer) {
        this.writer = writer;
    }

    /**
     * Application problems carry their own type and detail.
     *
     * @param e the exception
     * @param response the response
     * @throws IOException when the response cannot be written
     */
    @ExceptionHandler(ProblemException.class)
    public void problem(ProblemException e, HttpServletResponse response) throws IOException {
        if (e.problemType().status() >= 500) {
            LOG.error("Request failed: {}", e.getMessage(), e.getCause() == null ? e : e.getCause());
        } else {
            LOG.info("Request rejected with {}: {}", e.problemType().status(), e.getMessage());
        }
        writer.write(response, e.problemType(), e.getMessage(), e.issues());
    }

    /**
     * Maps the exception to a problem answer.
     *
     * @throws IOException when the response cannot be written
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public void tooLarge(MaxUploadSizeExceededException e, HttpServletResponse response) throws IOException {
        LOG.info("Upload rejected: too large");
        writer.write(
                response,
                ProblemType.BAD_REQUEST,
                "The request exceeds the size limit (schema file at most 5 MB).",
                List.of());
    }

    /**
     * Maps the exception to a problem answer.
     *
     * @throws IOException when the response cannot be written
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public void unsupported(HttpMediaTypeNotSupportedException e, HttpServletResponse response) throws IOException {
        writer.write(
                response,
                ProblemType.UNSUPPORTED_MEDIA_TYPE,
                "Server refused to accept the request because the message content format is not supported.",
                List.of());
    }

    /**
     * Maps the exception to a problem answer.
     *
     * @throws IOException when the response cannot be written
     */
    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public void notAcceptable(HttpMediaTypeNotAcceptableException e, HttpServletResponse response) throws IOException {
        writer.write(
                response,
                ProblemType.NOT_ACCEPTABLE,
                "Server cannot produce a response matching the list of acceptable values defined in the request's "
                        + "Accept header.",
                List.of());
    }

    /**
     * Maps the exception to a problem answer.
     *
     * @throws IOException when the response cannot be written
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public void methodNotAllowed(HttpRequestMethodNotSupportedException e, HttpServletResponse response)
            throws IOException {
        if (e.getSupportedHttpMethods() != null) {
            response.setHeader(
                    "Allow",
                    String.join(
                            ", ",
                            e.getSupportedHttpMethods().stream()
                                    .map(Object::toString)
                                    .toList()));
        }
        writer.write(
                response,
                ProblemType.METHOD_NOT_ALLOWED,
                "Method " + e.getMethod() + " is not allowed on this resource.",
                List.of());
    }

    /**
     * Maps the exception to a problem answer.
     *
     * @throws IOException when the response cannot be written
     */
    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public void noResource(Exception e, HttpServletResponse response) throws IOException {
        writer.write(response, ProblemType.NOT_FOUND, "The requested resource was not found.", List.of());
    }

    /**
     * Maps the exception to a problem answer.
     *
     * @throws IOException when the response cannot be written
     */
    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class,
        MissingServletRequestPartException.class,
        ServletRequestBindingException.class,
        MultipartException.class
    })
    public void badRequest(Exception e, HttpServletResponse response) throws IOException {
        LOG.info("Malformed request: {}", e.getClass().getSimpleName());
        writer.write(response, ProblemType.BAD_REQUEST, badRequestDetail(e), List.of());
    }

    private static String badRequestDetail(Exception e) {
        if (e instanceof MethodArgumentTypeMismatchException mismatch) {
            return "Parameter '" + mismatch.getName() + "' has an invalid value.";
        }
        if (e instanceof HttpMessageNotReadableException) {
            return "The request body is missing or is not valid JSON.";
        }
        if (e instanceof MultipartException) {
            return "The request body is not a valid multipart/form-data body.";
        }
        return "The request is not valid.";
    }

    /**
     * Anything else is an internal failure (D37): 500 without internals.
     *
     * @param e the exception
     * @param request the request
     * @param response the response
     * @throws IOException when the response cannot be written
     */
    @ExceptionHandler(Exception.class)
    public void unexpected(Exception e, HttpServletRequest request, HttpServletResponse response) throws IOException {
        LOG.error("Unexpected failure on {} {}", request.getMethod(), request.getRequestURI(), e);
        writer.write(response, ProblemType.INTERNAL_SERVER_ERROR, "Internal Server Error", List.of());
    }
}
