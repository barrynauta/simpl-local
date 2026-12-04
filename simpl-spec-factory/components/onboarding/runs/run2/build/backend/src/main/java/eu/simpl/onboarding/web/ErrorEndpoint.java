package eu.simpl.onboarding.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Anything that reaches the servlet error page still answers in the D4 format. */
@RestController
public class ErrorEndpoint implements ErrorController {

    private final ProblemWriter problems;

    public ErrorEndpoint(ProblemWriter problems) {
        this.problems = problems;
    }

    @RequestMapping("/error")
    public void error(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer i ? i : 500;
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
        Object ex = request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        if (ex instanceof Throwable t && GlobalExceptionHandler.isStoreDown(t)) {
            type = ProblemType.DEPENDENCY_UNAVAILABLE;
        }
        problems.write(response, type, type.title());
    }
}
