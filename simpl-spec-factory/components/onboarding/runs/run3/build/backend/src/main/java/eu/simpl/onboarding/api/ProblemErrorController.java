package eu.simpl.onboarding.api;

import eu.simpl.onboarding.web.ProblemType;
import eu.simpl.onboarding.web.ProblemWriter;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Errors raised outside the controllers (container errors, filters) also answer in the D4 format. */
@RestController
public class ProblemErrorController implements ErrorController {

    @RequestMapping("/error")
    public void error(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer i ? i : 500;
        Throwable error = (Throwable) request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        ProblemType type = Arrays.stream(ProblemType.values())
                .filter(t -> t.status() == status)
                .findFirst()
                .orElse(status < 500 ? ProblemType.INVALID_INPUT : ProblemType.INTERNAL_ERROR);
        if (error != null && ProblemHandler.storeDown(error)) {
            type = ProblemType.DEPENDENCY_UNAVAILABLE;
        }
        ProblemWriter.write(response, type, type.title());
    }
}
