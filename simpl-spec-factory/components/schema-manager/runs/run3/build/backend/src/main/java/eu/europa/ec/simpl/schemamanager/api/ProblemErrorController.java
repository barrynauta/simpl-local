package eu.europa.ec.simpl.schemamanager.api;

import eu.europa.ec.simpl.schemamanager.domain.ProblemType;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Errors raised outside Spring MVC (by the servlet container or a filter) also get a problem
 * answer instead of an HTML or default JSON page.
 */
@RestController
public class ProblemErrorController implements ErrorController {

    private final ProblemWriter writer;

    public ProblemErrorController(ProblemWriter writer) {
        this.writer = writer;
    }

    /**
     * Writes the problem for the status the container set.
     *
     * @param request the request
     * @param response the response
     * @throws IOException when the response cannot be written
     */
    @RequestMapping("/error")
    public void error(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer value ? value : 500;
        writer.write(response, typeFor(status), detailFor(status), List.of());
    }

    static ProblemType typeFor(int status) {
        for (ProblemType type : ProblemType.values()) {
            if (type.status() == status && type != ProblemType.IANA_NOT_FOUND) {
                return type;
            }
        }
        return status >= 500 ? ProblemType.INTERNAL_SERVER_ERROR : ProblemType.BAD_REQUEST;
    }

    private static String detailFor(int status) {
        return switch (status) {
            case 400 -> "The request is not valid.";
            case 401 -> "Invalid or expired token";
            case 403 -> "Access to the requested resource is forbidden.";
            case 404 -> "The requested resource was not found.";
            case 405 -> "The method is not allowed on this resource.";
            case 413 -> "The request exceeds the size limit.";
            default -> status >= 500 ? "Internal Server Error" : "The request is not valid.";
        };
    }
}
