package eu.europa.ec.simpl.offboarding.exception;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;

/**
 * An error that is answered as an RFC 9457 Problem Details object with exactly the members of D4.
 */
public class ProblemException extends RuntimeException {

    private final ProblemType type;

    public ProblemException(ProblemType type, String detail) {
        super(detail);
        this.type = type;
    }

    public ProblemException(ProblemType type, String detail, Throwable cause) {
        super(detail, cause);
        this.type = type;
    }

    public ProblemType getType() {
        return type;
    }
}
