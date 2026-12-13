package eu.europa.ec.simpl.schemamanager.api;

import eu.europa.ec.simpl.schemamanager.domain.ConflictException;
import eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException;
import eu.europa.ec.simpl.schemamanager.domain.NotFoundException;
import eu.europa.ec.simpl.schemamanager.domain.SchemaManagerException;
import eu.europa.ec.simpl.schemamanager.domain.UnsupportedEventTypeException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Turns every failure into a problem response of the contract. Internal details are logged, not returned. */
@RestControllerAdvice
public class ApiExceptionHandler {

    /** Detail of a 415 (OpenAPI example). */
    public static final String UNSUPPORTED_MEDIA_TYPE_DETAIL =
            "Server refused to accept the request because the message content format is not supported.";

    /** Detail of a 406 caused by content negotiation (OpenAPI example). */
    public static final String NOT_ACCEPTABLE_DETAIL = "Server cannot produce a response matching the list of"
            + " acceptable values defined in the request's proactive content negotiation headers.";

    /** Detail of a 500 (OpenAPI example). */
    public static final String INTERNAL_DETAIL = "Internal Server Error";

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final ProblemWriter problems;

    /**
     * @param problems problem writer
     */
    public ApiExceptionHandler(ProblemWriter problems) {
        this.problems = problems;
    }

    /**
     * @param e a domain failure
     * @param response the response
     * @throws IOException when writing fails
     */
    @ExceptionHandler(SchemaManagerException.class)
    public void domain(SchemaManagerException e, HttpServletResponse response) throws IOException {
        ProblemType type = typeOf(e);
        LOG.atInfo()
                .addKeyValue("status", type.status())
                .addKeyValue("problemType", type.type())
                .addKeyValue("detail", e.detail())
                .log("Request refused");
        problems.write(response, type, e.detail(), e.issues());
    }

    static ProblemType typeOf(SchemaManagerException e) {
        if (e instanceof NotFoundException notFound) {
            return notFound.isIanaType() ? ProblemType.IANA_NOT_FOUND : ProblemType.NOT_FOUND;
        }
        if (e instanceof ConflictException) {
            return ProblemType.CONFLICT;
        }
        if (e instanceof UnsupportedEventTypeException) {
            return ProblemType.NOT_ACCEPTABLE;
        }
        if (e instanceof InvalidRequestException) {
            return ProblemType.BAD_REQUEST;
        }
        return ProblemType.INTERNAL_SERVER_ERROR;
    }

    /**
     * @param e unsupported content type
     * @param response the response
     * @throws IOException when writing fails
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public void unsupportedMediaType(HttpMediaTypeNotSupportedException e, HttpServletResponse response)
            throws IOException {
        problems.write(response, ProblemType.UNSUPPORTED_MEDIA_TYPE, UNSUPPORTED_MEDIA_TYPE_DETAIL, List.of());
    }

    /**
     * @param e not acceptable
     * @param response the response
     * @throws IOException when writing fails
     */
    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public void notAcceptable(HttpMediaTypeNotAcceptableException e, HttpServletResponse response) throws IOException {
        problems.write(response, ProblemType.NOT_ACCEPTABLE, NOT_ACCEPTABLE_DETAIL, List.of());
    }

    /**
     * @param e method not declared for the path
     * @param response the response
     * @throws IOException when writing fails
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public void methodNotAllowed(HttpRequestMethodNotSupportedException e, HttpServletResponse response)
            throws IOException {
        Set<HttpMethod> allowed = e.getSupportedHttpMethods();
        if (allowed != null && !allowed.isEmpty()) {
            response.setHeader(
                    HttpHeaders.ALLOW,
                    allowed.stream().map(HttpMethod::name).sorted().collect(Collectors.joining(", ")));
        }
        problems.write(
                response,
                ProblemType.METHOD_NOT_ALLOWED,
                "Method " + e.getMethod() + " is not supported for this resource.",
                List.of());
    }

    /**
     * @param e a request that cannot be read or bound
     * @param response the response
     * @throws IOException when writing fails
     */
    @ExceptionHandler({
        HttpMessageNotReadableException.class,
        MultipartException.class,
        MissingServletRequestPartException.class,
        ServletRequestBindingException.class,
        MethodArgumentTypeMismatchException.class
    })
    public void unreadable(Exception e, HttpServletResponse response) throws IOException {
        LOG.atInfo().addKeyValue("reason", e.getClass().getSimpleName()).log("Unreadable request");
        String detail = e instanceof MultipartException
                ? "The multipart request cannot be read or is too large."
                : "The request cannot be read.";
        problems.write(response, ProblemType.BAD_REQUEST, detail, List.of());
    }

    /**
     * @param e no such path
     * @param response the response
     * @throws IOException when writing fails
     */
    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public void noSuchPath(Exception e, HttpServletResponse response) throws IOException {
        problems.write(response, ProblemType.NOT_FOUND, "The requested resource does not exist.", List.of());
    }

    /**
     * @param e any other failure, for example the store being down
     * @param request the request
     * @param response the response
     * @throws IOException when writing fails
     */
    @ExceptionHandler(Exception.class)
    public void internal(Exception e, HttpServletRequest request, HttpServletResponse response) throws IOException {
        LOG.atError()
                .setCause(e)
                .addKeyValue("method", request.getMethod())
                .addKeyValue("path", request.getRequestURI())
                .log("Request failed with an internal error");
        problems.write(response, ProblemType.INTERNAL_SERVER_ERROR, INTERNAL_DETAIL, List.of());
    }
}
