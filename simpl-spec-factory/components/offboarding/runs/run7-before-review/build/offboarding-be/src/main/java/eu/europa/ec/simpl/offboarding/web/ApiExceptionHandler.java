package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.OffboardingException;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.service.StoreUnavailableException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Every error of a controller in the problem form; never a stack trace (OFFB-3/AC8, OFFB-11/AC11). */
@Slf4j
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class ApiExceptionHandler {
    private final ProblemWriter problems;

    @ExceptionHandler(OffboardingException.class)
    public ResponseEntity<Object> refused(OffboardingException e, HttpServletRequest request) {
        if (e.type().status() >= 500) {
            log.warn("answered {}: {}", e.type().status(), e.getMessage(), e.getCause());
        }
        return problems.entity(request, e.type(), e.getMessage());
    }

    @ExceptionHandler({
        DataAccessException.class,
        org.springframework.transaction.TransactionException.class,
        StoreUnavailableException.class
    })
    public ResponseEntity<Object> store(RuntimeException e, HttpServletRequest request) {
        log.warn("store unavailable: {}", e.getMessage());
        return problems.entity(request, ProblemType.DEPENDENCY_UNAVAILABLE, "The store is unavailable");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> unexpected(Exception e, HttpServletRequest request) {
        log.error("unexpected error", e);
        return problems.entity(request, ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
    }
}
