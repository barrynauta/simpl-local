package eu.europa.ec.simpl.offboarding.web;

/** An answer in the problem format; detail is the occurrence message (no internal data). */
public class ApiException extends RuntimeException {
    private final ProblemType type;
    private final transient String allow;

    public ApiException(ProblemType type, String detail) {
        this(type, detail, null);
    }

    public ApiException(ProblemType type, String detail, String allow) {
        super(detail);
        this.type = type;
        this.allow = allow;
    }

    public ProblemType type() {
        return type;
    }

    public String allow() {
        return allow;
    }
}
