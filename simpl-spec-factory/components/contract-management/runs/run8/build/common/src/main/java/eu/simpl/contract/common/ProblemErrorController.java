package eu.simpl.contract.common;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Answers errors raised outside the controllers (container level) as problems, never as HTML. */
@RestController
public class ProblemErrorController implements ErrorController {

    private final ProblemWriter problems;

    public ProblemErrorController(ProblemWriter problems) {
        this.problems = problems;
    }

    @RequestMapping("/error")
    public ResponseEntity<byte[]> error(HttpServletRequest request) {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer value ? value : 500;
        Object exception = request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        if (exception instanceof Throwable t && GlobalExceptionHandler.hasCause(t, PayloadTooLargeException.class)) {
            status = 413;
        }
        ProblemType type = ProblemType.ofStatus(status);
        String detail = status >= 500 ? GlobalExceptionHandler.INTERNAL_DETAIL : type.title();
        return problems.entity(request, new ApiException(type, detail), exception instanceof Throwable t ? t : null);
    }
}
