package eu.simpl.onboarding.web;

/** A failure with a decided problem type (D4); the detail is the occurrence message shown to the client. */
public class ApiException extends RuntimeException {

    private final ProblemType type;
    private final String detail;

    public ApiException(ProblemType type, String detail) {
        super(type.code() + ": " + detail);
        this.type = type;
        this.detail = detail;
    }

    public ProblemType type() {
        return type;
    }

    public String detail() {
        return detail;
    }

    public static ApiException invalid(String detail) {
        return new ApiException(ProblemType.INVALID_INPUT, detail);
    }

    public static ApiException notFound(String detail) {
        return new ApiException(ProblemType.RESOURCE_NOT_FOUND, detail);
    }

    public static ApiException state(String detail) {
        return new ApiException(ProblemType.INVALID_STATE, detail);
    }

    public static ApiException notPermitted() {
        return new ApiException(ProblemType.INVALID_STATE, "Operation not permitted");
    }

    public static ApiException precondition(String detail) {
        return new ApiException(ProblemType.PRECONDITION_NOT_MET, detail);
    }
}
