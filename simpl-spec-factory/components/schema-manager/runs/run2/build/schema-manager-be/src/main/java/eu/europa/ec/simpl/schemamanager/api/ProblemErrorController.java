package eu.europa.ec.simpl.schemamanager.api;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Answers failures that happen outside the controllers (container errors, filters) with a problem
 * response instead of the default error page.
 */
@Controller
public class ProblemErrorController implements ErrorController {

    private final ProblemWriter problems;

    /**
     * @param problems problem writer
     */
    public ProblemErrorController(ProblemWriter problems) {
        this.problems = problems;
    }

    /**
     * @param request the failed request
     * @param response the response
     * @throws IOException when writing fails
     */
    @RequestMapping("/error")
    public void error(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer value ? value : 500;
        ProblemType type =
                switch (status) {
                    case 400, 413, 414, 431 -> ProblemType.BAD_REQUEST;
                    case 401 -> ProblemType.UNAUTHORIZED;
                    case 403 -> ProblemType.FORBIDDEN;
                    case 404 -> ProblemType.NOT_FOUND;
                    case 405 -> ProblemType.METHOD_NOT_ALLOWED;
                    case 406 -> ProblemType.NOT_ACCEPTABLE;
                    case 415 -> ProblemType.UNSUPPORTED_MEDIA_TYPE;
                    default -> ProblemType.INTERNAL_SERVER_ERROR;
                };
        String detail =
                switch (type) {
                    case UNAUTHORIZED -> ProblemType.UNAUTHORIZED.title();
                    case FORBIDDEN -> "Access to the requested resource is forbidden.";
                    case NOT_FOUND -> "The requested resource does not exist.";
                    case INTERNAL_SERVER_ERROR -> ApiExceptionHandler.INTERNAL_DETAIL;
                    case UNSUPPORTED_MEDIA_TYPE -> ApiExceptionHandler.UNSUPPORTED_MEDIA_TYPE_DETAIL;
                    case NOT_ACCEPTABLE -> ApiExceptionHandler.NOT_ACCEPTABLE_DETAIL;
                    default -> "The request cannot be processed.";
                };
        problems.write(response, type, detail, List.of());
    }
}
