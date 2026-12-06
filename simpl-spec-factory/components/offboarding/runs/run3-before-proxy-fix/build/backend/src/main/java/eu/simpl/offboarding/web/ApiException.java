package eu.simpl.offboarding.web;

/** An answer with a problem body; nothing is recorded for it (A19). */
public class ApiException extends RuntimeException {
    private final transient ProblemType type;

    public ApiException(ProblemType type, String detail) {
        super(detail);
        this.type = type;
    }

    public ProblemType type() {
        return type;
    }

    public static ApiException badInput(String detail) {
        return new ApiException(ProblemType.INVALID_INPUT, detail);
    }

    public static ApiException notFound(String detail) {
        return new ApiException(ProblemType.RESOURCE_NOT_FOUND, detail);
    }

    public static ApiException invalidState(String detail) {
        return new ApiException(ProblemType.INVALID_STATE, detail);
    }

    public static ApiException inUse(String detail) {
        return new ApiException(ProblemType.RESOURCE_IN_USE, detail);
    }

    public static ApiException unavailable(String detail) {
        return new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, detail);
    }
}
