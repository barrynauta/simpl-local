package eu.simpl.onboarding.common;

/**
 * The one exception class of the component (rule CODE-43): the problem type gives the HTTP status and the URN, the
 * message becomes the problem detail and must not reveal internals.
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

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

    public static ApiException notFound(String detail) {
        return new ApiException(ProblemType.RESOURCE_NOT_FOUND, detail);
    }

    public static ApiException invalidState(String detail) {
        return new ApiException(ProblemType.INVALID_STATE, detail);
    }

    public static ApiException precondition(String detail) {
        return new ApiException(ProblemType.PRECONDITION_NOT_MET, detail);
    }

    public static ApiException forbidden(String detail) {
        return new ApiException(ProblemType.ACCESS_DENIED, detail);
    }
}
