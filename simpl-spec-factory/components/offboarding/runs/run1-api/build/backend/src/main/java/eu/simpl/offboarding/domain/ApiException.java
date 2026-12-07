package eu.simpl.offboarding.domain;

/** An error answer with a problem type of the Offboarding API (D4 form). */
public class ApiException extends RuntimeException {
    private final int status;
    private final String type;

    public ApiException(int status, String type, String detail) {
        super(detail);
        this.status = status;
        this.type = type;
    }

    public int status() {
        return status;
    }

    public String type() {
        return type;
    }

    public static ApiException invalidInput(String detail) {
        return new ApiException(400, "invalidInput", detail);
    }

    public static ApiException notFound(String detail) {
        return new ApiException(404, "resourceNotFound", detail);
    }

    public static ApiException invalidState(String detail) {
        return new ApiException(409, "invalidState", detail);
    }

    public static ApiException inUse(String detail) {
        return new ApiException(409, "resourceInUse", detail);
    }

    public static ApiException sameOperator(String detail) {
        return new ApiException(409, "sameOperator", detail);
    }

    public static ApiException unavailable(String detail) {
        return new ApiException(503, "dependencyUnavailable", detail);
    }
}
