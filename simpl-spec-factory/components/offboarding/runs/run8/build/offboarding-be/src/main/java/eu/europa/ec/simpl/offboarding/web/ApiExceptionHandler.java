package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.ApiProblem;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.store.StoreUnavailableException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import lombok.extern.log4j.Log4j2;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns every exception into a problem answer (D113). A lost store, in any form, answers 503 (REG-006);
 * anything unexpected answers 500 internalError without internals.
 */
@Log4j2
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

    private final ProblemWriter problems;

    public ApiExceptionHandler(ProblemWriter problems) {
        this.problems = problems;
    }

    @ExceptionHandler(ApiProblem.class)
    public ResponseEntity<Map<String, Object>> problem(ApiProblem e, HttpServletRequest request) {
        if (e.type() == ProblemType.DEPENDENCY_UNAVAILABLE) {
            log.warn("Answering 503: {}", e.getMessage(), e.getCause());
        }
        return answer(request, e.type(), e.getMessage());
    }

    @ExceptionHandler({StoreUnavailableException.class, DataAccessException.class, TransactionException.class})
    public ResponseEntity<Map<String, Object>> store(RuntimeException e, HttpServletRequest request) {
        log.warn("The store could not be used: {}", e.toString());
        return answer(
                request, ProblemType.DEPENDENCY_UNAVAILABLE, "The store of the Offboarding service is unavailable.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> other(Exception e, HttpServletRequest request) {
        Throwable cause = e;
        while (cause != null) {
            if (cause instanceof DataAccessException
                    || cause instanceof TransactionException
                    || cause instanceof StoreUnavailableException) {
                return store((RuntimeException) cause, request);
            }
            cause = cause.getCause();
        }
        log.error("Unexpected error", e);
        return answer(request, ProblemType.INTERNAL_ERROR, "An unexpected error occurred.");
    }

    private ResponseEntity<Map<String, Object>> answer(HttpServletRequest request, ProblemType type, String detail) {
        problems.count(request, type);
        return ResponseEntity.status(type.status())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(ProblemWriter.body(type, detail));
    }
}
