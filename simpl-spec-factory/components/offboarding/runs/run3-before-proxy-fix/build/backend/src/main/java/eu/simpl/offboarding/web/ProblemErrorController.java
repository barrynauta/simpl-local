package eu.simpl.offboarding.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Errors raised by the container itself (malformed requests) also answer in the D4 form. */
@RestController
public class ProblemErrorController implements ErrorController {
    private final Problems problems;

    public ProblemErrorController(Problems problems) {
        this.problems = problems;
    }

    @RequestMapping("/error")
    public ResponseEntity<byte[]> error(HttpServletRequest request) {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer i ? i : 500;
        return problems.entity(request, forStatus(status), null);
    }

    static ProblemType forStatus(int status) {
        for (ProblemType t : ProblemType.values()) {
            if (t.status() == status && t != ProblemType.RESOURCE_IN_USE && t != ProblemType.SAME_OPERATOR) {
                return t;
            }
        }
        return status >= 500 ? ProblemType.INTERNAL_ERROR : ProblemType.INVALID_INPUT;
    }
}
