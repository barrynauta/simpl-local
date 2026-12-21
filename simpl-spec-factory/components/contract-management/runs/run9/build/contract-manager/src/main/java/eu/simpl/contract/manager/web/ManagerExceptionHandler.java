package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.ProblemResponder;
import eu.simpl.contract.manager.store.ConcurrentChangeException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** A concurrent change or a duplicate key is a state conflict (409), not a server error. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ManagerExceptionHandler {

    private final ProblemResponder problems;

    public ManagerExceptionHandler(ProblemResponder problems) {
        this.problems = problems;
    }

    @ExceptionHandler({ConcurrentChangeException.class, DuplicateKeyException.class})
    public ResponseEntity<byte[]> conflict(RuntimeException e, HttpServletRequest request) {
        return problems.entity(request, ApiException.conflict("The usage contract changed meanwhile; try again"));
    }
}
