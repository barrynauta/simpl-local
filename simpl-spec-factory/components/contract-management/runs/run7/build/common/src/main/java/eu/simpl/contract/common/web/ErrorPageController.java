package eu.simpl.contract.common.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Container errors (outside Spring MVC) also answer with a problem body. */
@RestController
public class ErrorPageController implements ErrorController {
    private final ProblemWriter writer;

    public ErrorPageController(ProblemWriter writer) {
        this.writer = writer;
    }

    @RequestMapping("/error")
    public void error(HttpServletRequest rq, HttpServletResponse rs) throws IOException {
        Object code = rq.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer i ? i : 500;
        ProblemType type = switch (status) {
            case 400 -> ProblemType.BAD_REQUEST;
            case 401 -> ProblemType.UNAUTHORIZED;
            case 403 -> ProblemType.FORBIDDEN;
            case 404 -> ProblemType.NOT_FOUND;
            case 405 -> ProblemType.METHOD_NOT_ALLOWED;
            case 406 -> ProblemType.NOT_ACCEPTABLE;
            case 413 -> ProblemType.PAYLOAD_TOO_LARGE;
            case 415 -> ProblemType.UNSUPPORTED_MEDIA_TYPE;
            default -> status >= 400 && status < 500 ? ProblemType.BAD_REQUEST : ProblemType.INTERNAL_SERVER_ERROR;
        };
        String detail = switch (type) {
            case NOT_FOUND -> Messages.NO_PATH;
            case PAYLOAD_TOO_LARGE -> Messages.TOO_LARGE;
            case INTERNAL_SERVER_ERROR -> Messages.INTERNAL;
            default -> Messages.VALIDATION;
        };
        writer.write(rq, rs, type, detail, List.of());
    }
}
