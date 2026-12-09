package eu.simpl.onboarding.web;

/** The one exception of the component (CODE-43): a problem type plus the occurrence message for detail. */
public class ApiException extends RuntimeException {

    private final ProblemType type;

    public ApiException(ProblemType type, String detail) {
        super(detail);
        this.type = type;
    }

    public ApiException(ProblemType type, String detail, Throwable cause) {
        super(detail, cause);
        this.type = type;
    }

    public ProblemType type() {
        return type;
    }

    public static ApiException invalid(String detail) {
        return new ApiException(ProblemType.INVALID_INPUT, detail);
    }

    public static ApiException precondition(String detail) {
        return new ApiException(ProblemType.PRECONDITION_NOT_MET, detail);
    }

    public static ApiException notFound(String detail) {
        return new ApiException(ProblemType.RESOURCE_NOT_FOUND, detail);
    }

    public static ApiException invalidState(String detail) {
        return new ApiException(ProblemType.INVALID_STATE, detail);
    }

    public static ApiException operationNotPermitted() {
        return new ApiException(ProblemType.INVALID_STATE, "Operation not permitted");
    }
}
