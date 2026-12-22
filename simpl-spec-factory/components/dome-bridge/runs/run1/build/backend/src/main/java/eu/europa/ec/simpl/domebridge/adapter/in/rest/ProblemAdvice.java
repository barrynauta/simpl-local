package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** The one place where exceptions become answers. Every fault of the Bridge or its own stores is a 500 (D26). */
@RestControllerAdvice
class ProblemAdvice {

    private static final Logger LOG = LoggerFactory.getLogger(ProblemAdvice.class);

    private final ProblemWriter problems;

    ProblemAdvice(ProblemWriter problems) {
        this.problems = problems;
    }

    @ExceptionHandler
    void onProblem(ProblemException problem, HttpServletResponse response) throws IOException {
        LOG.info("Answered {} {}", problem.type().status(), problem.type().urn());
        problems.write(response, problem);
    }

    /** An unknown path on the management port; the API itself checks its paths before. */
    @ExceptionHandler
    void onUnknownPath(NoResourceFoundException unknown, HttpServletResponse response) throws IOException {
        LOG.debug("No such resource", unknown);
        problems.write(response, ProblemType.NOT_FOUND);
    }

    @ExceptionHandler
    void onFault(Exception fault, HttpServletResponse response) throws IOException {
        LOG.error("The request failed", fault);
        problems.write(response, ProblemType.INTERNAL_ERROR);
    }
}
