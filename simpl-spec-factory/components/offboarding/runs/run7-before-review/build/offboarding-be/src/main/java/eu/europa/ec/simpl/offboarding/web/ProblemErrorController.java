package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Errors raised outside the controllers (container, filters) also answer in the problem form, never a 5xx page. */
@RestController
@RequiredArgsConstructor
public class ProblemErrorController implements ErrorController {
    private final ProblemWriter problems;

    @RequestMapping("/error")
    public ResponseEntity<Object> error(HttpServletRequest request) {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer i ? i : 500;
        return problems.entity(request, typeFor(status), null);
    }

    static ProblemType typeFor(int status) {
        return Arrays.stream(ProblemType.values())
                .filter(t -> t.status() == status && t != ProblemType.RESOURCE_IN_USE && t != ProblemType.SAME_OPERATOR)
                .findFirst()
                .orElse(status >= 500 ? ProblemType.INTERNAL_ERROR : ProblemType.INVALID_INPUT);
    }
}
