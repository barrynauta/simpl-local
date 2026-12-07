package eu.simpl.offboarding.web;

import eu.simpl.offboarding.domain.ApiProblem;
import eu.simpl.offboarding.domain.ProblemType;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Every error answer in the D4 form, never a stack trace or an internal host name (BLG-err-sanit). */
public final class ErrorHandling {

    private ErrorHandling() {
    }

    /** Exceptions of the controllers. */
    @RestControllerAdvice
    public static class Advice {
        private static final Logger LOG = LoggerFactory.getLogger(Advice.class);
        private final ProblemWriter problems;

        public Advice(ProblemWriter problems) {
            this.problems = problems;
        }

        @ExceptionHandler(ApiProblem.class)
        public void problem(ApiProblem e, HttpServletRequest req, HttpServletResponse res) throws IOException {
            problems.write(req, res, e.type(), e.detail());
        }

        @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
        public void notAcceptable(HttpServletRequest req, HttpServletResponse res) throws IOException {
            problems.write(req, res, ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type");
        }

        @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
        public void unsupported(HttpServletRequest req, HttpServletResponse res) throws IOException {
            problems.write(req, res, ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json");
        }

        @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
        public void method(HttpServletRequest req, HttpServletResponse res) throws IOException {
            problems.write(req, res, ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path");
        }

        /** Request lines and parameters the container cannot parse (fuzzing: a multipart type without boundary). */
        @ExceptionHandler({org.apache.tomcat.util.http.InvalidParameterException.class,
                org.springframework.web.multipart.MultipartException.class,
                org.springframework.web.bind.ServletRequestBindingException.class,
                org.springframework.beans.TypeMismatchException.class,
                org.springframework.http.converter.HttpMessageNotReadableException.class})
        public void unreadable(HttpServletRequest req, HttpServletResponse res) throws IOException {
            problems.write(req, res, ProblemType.INVALID_INPUT, "The request could not be read");
        }

        @ExceptionHandler(NoResourceFoundException.class)
        public void notFound(HttpServletRequest req, HttpServletResponse res) throws IOException {
            problems.write(req, res, ProblemType.RESOURCE_NOT_FOUND, "The resource does not exist");
        }

        @ExceptionHandler({DataAccessResourceFailureException.class, TransientDataAccessException.class})
        public void store(HttpServletRequest req, HttpServletResponse res) throws IOException {
            problems.write(req, res, ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable");
        }

        @ExceptionHandler(Exception.class)
        public void unexpected(Exception e, HttpServletRequest req, HttpServletResponse res) throws IOException {
            LOG.error("unexpected error: {}", e.getClass().getName());
            problems.write(req, res, ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
        }
    }

    /** Errors raised by the container before a controller (for example a malformed URL). */
    @RestController
    public static class Errors implements ErrorController {
        private final ProblemWriter problems;

        public Errors(ProblemWriter problems) {
            this.problems = problems;
        }

        @RequestMapping("/error")
        public void error(HttpServletRequest req, HttpServletResponse res) throws IOException {
            Object code = req.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
            // a direct call of /error (no forwarded error) is a path that does not exist
            int status = code instanceof Integer i ? i : 404;
            ProblemType type = switch (status) {
                case 400 -> ProblemType.INVALID_INPUT;
                case 401 -> ProblemType.AUTHENTICATION_REQUIRED;
                case 403 -> ProblemType.ACCESS_DENIED;
                case 404 -> ProblemType.RESOURCE_NOT_FOUND;
                case 405 -> ProblemType.METHOD_NOT_ALLOWED;
                case 406 -> ProblemType.NOT_ACCEPTABLE;
                case 413 -> ProblemType.PAYLOAD_TOO_LARGE;
                case 415 -> ProblemType.UNSUPPORTED_MEDIA_TYPE;
                case 503 -> ProblemType.DEPENDENCY_UNAVAILABLE;
                default -> status >= 400 && status < 500 ? ProblemType.INVALID_INPUT : ProblemType.INTERNAL_ERROR;
            };
            problems.write(req, res, type, type.title());
        }
    }
}
