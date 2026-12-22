package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import eu.europa.ec.simpl.domebridge.domain.ProblemType;

/** The answer to a caller whose request failed on DOME; no DOME detail is passed on (DOME-R11, D9). */
final class DomeProblems {

    private DomeProblems() {}

    static ProblemException of(DomeException failure) {
        return switch (failure) {
            case DomeException.CircuitOpen open -> ProblemException.circuitOpen(open.retryAfterSeconds());
            case DomeException.Technical technical
            when technical.isAnswerLost() -> new ProblemException(ProblemType.DOME_UNAVAILABLE);
            default -> new ProblemException(ProblemType.DOME_ERROR);
        };
    }
}
