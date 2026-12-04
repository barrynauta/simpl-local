package eu.simpl.onboarding.common;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Errors that the servlet container answers before Spring MVC sees the request (for example TRACE, refused by Tomcat
 * with 405, or a malformed request line) come here through the error dispatch. They get the same RFC 9457 problem as
 * every other error (decision D4), never the framework's default error body.
 */
@RestController
public class ProblemErrorController implements ErrorController {

    private static final Map<Integer, ProblemType> BY_STATUS = Map.of(
            400, ProblemType.INVALID_INPUT,
            401, ProblemType.AUTHENTICATION_REQUIRED,
            403, ProblemType.ACCESS_DENIED,
            404, ProblemType.RESOURCE_NOT_FOUND,
            405, ProblemType.METHOD_NOT_ALLOWED,
            406, ProblemType.NOT_ACCEPTABLE,
            413, ProblemType.PAYLOAD_TOO_LARGE,
            415, ProblemType.UNSUPPORTED_MEDIA_TYPE,
            503, ProblemType.DEPENDENCY_UNAVAILABLE);

    /**
     * Writes the problem for the status the container set.
     *
     * @param request the error dispatch
     * @return the problem
     */
    @RequestMapping("/error")
    public ResponseEntity<ProblemBody> error(HttpServletRequest request) {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer i ? i : 500;
        ProblemType type = problemFor(status);
        HttpHeaders headers = new HttpHeaders();
        if (type == ProblemType.METHOD_NOT_ALLOWED) {
            headers.setAllow(java.util.Set.of(
                    HttpMethod.GET, HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE));
        }
        return ProblemResponses.entity(type, detailFor(type), headers);
    }

    static ProblemType problemFor(int status) {
        ProblemType type = BY_STATUS.get(status);
        if (type != null) {
            return type;
        }
        return status >= 400 && status < 500 ? ProblemType.INVALID_INPUT : ProblemType.INTERNAL_ERROR;
    }

    private static String detailFor(ProblemType type) {
        return switch (type) {
            case METHOD_NOT_ALLOWED -> "The method is not allowed on this resource";
            case RESOURCE_NOT_FOUND -> "The resource does not exist";
            case INTERNAL_ERROR -> "An unexpected error occurred";
            default -> "The request could not be processed";
        };
    }
}
