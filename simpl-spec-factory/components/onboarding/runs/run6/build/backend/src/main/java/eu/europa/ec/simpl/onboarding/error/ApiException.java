package eu.europa.ec.simpl.onboarding.error;

/** A business error with a defined problem answer (CODE-36). The message is safe to show to the caller. */
public class ApiException extends RuntimeException {

    private final ProblemType type;
    private final String title;
    private final int status;

    public ApiException(ProblemType type, String title, String detail) {
        this(type, type.status().value(), title, detail);
    }

    public ApiException(ProblemType type, int status, String title, String detail) {
        super(detail);
        this.type = type;
        this.status = status;
        this.title = title;
    }

    public ProblemType type() {
        return type;
    }

    public String title() {
        return title;
    }

    public int status() {
        return status;
    }

    /** 400 with the message as title and detail. */
    public static ApiException badRequest(String message) {
        return new ApiException(ProblemType.BAD_REQUEST, message, message);
    }

    /** 404 with a fixed text that never reveals whether the object exists for someone else (D6). */
    public static ApiException notFound(String what) {
        return new ApiException(ProblemType.NOT_FOUND, "Not Found", what + " not found");
    }

    public static ApiException conflict(String message) {
        return new ApiException(ProblemType.CONFLICT, message, message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(ProblemType.FORBIDDEN, message, message);
    }

    /** 400 'Operation not permitted' for an illegal status move (D7 as amended). */
    public static ApiException operationNotPermitted() {
        return badRequest(Messages.OPERATION_NOT_PERMITTED);
    }

    /** 409 'Operation not permitted' for an action the current status does not allow (D10). */
    public static ApiException invalidState() {
        return conflict(Messages.OPERATION_NOT_PERMITTED);
    }

    /** 422 with the message as title and detail. */
    public static ApiException unprocessable(String message) {
        return new ApiException(ProblemType.UNPROCESSABLE_ENTITY, message, message);
    }

    public static ApiException unavailable(String dependency) {
        return new ApiException(
                ProblemType.SERVICE_UNAVAILABLE, "Service Unavailable", dependency + " is not available");
    }
}
