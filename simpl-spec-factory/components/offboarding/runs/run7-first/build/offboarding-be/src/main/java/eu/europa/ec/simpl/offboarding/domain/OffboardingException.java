package eu.europa.ec.simpl.offboarding.domain;

/** A refusal answered in the problem form. */
public class OffboardingException extends RuntimeException {
    private final ProblemType type;

    public OffboardingException(ProblemType type, String detail) {
        super(detail);
        this.type = type;
    }

    public OffboardingException(ProblemType type, String detail, Throwable cause) {
        super(detail, cause);
        this.type = type;
    }

    public ProblemType type() {
        return type;
    }
}
