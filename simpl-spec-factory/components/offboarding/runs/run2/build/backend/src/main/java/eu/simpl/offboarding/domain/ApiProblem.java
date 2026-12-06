package eu.simpl.offboarding.domain;

/** An answer in the D4 problem form: no attempt is recorded for it. */
public class ApiProblem extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient ProblemType type;

    public ApiProblem(ProblemType type, String detail) {
        super(detail, null, false, false);
        this.type = type;
    }

    public ProblemType type() {
        return type;
    }

    public String detail() {
        return getMessage();
    }
}
