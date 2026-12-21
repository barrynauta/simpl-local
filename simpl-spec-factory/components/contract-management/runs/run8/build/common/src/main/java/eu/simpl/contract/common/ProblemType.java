package eu.simpl.contract.common;

/** The problem types of decision D27, each with its HTTP status and title. */
public enum ProblemType {
    BAD_REQUEST("badRequest", 400, "Bad Request"),
    UNAUTHORIZED("unauthorized", 401, "Unauthorized"),
    FORBIDDEN("forbidden", 403, "Forbidden"),
    NOT_FOUND("notFound", 404, "Not Found"),
    METHOD_NOT_ALLOWED("methodNotAllowed", 405, "Method Not Allowed"),
    NOT_ACCEPTABLE("notAcceptable", 406, "Not Acceptable"),
    CONFLICT("conflict", 409, "Conflict"),
    PAYLOAD_TOO_LARGE("payloadTooLarge", 413, "Payload Too Large"),
    UNSUPPORTED_MEDIA_TYPE("unsupportedMediaType", 415, "Unsupported Media Type"),
    INTERNAL_SERVER_ERROR("internalServerError", 500, "Internal Server Error");

    public static final String PREFIX = "urn:problem-type:simpl:";

    private final String code;
    private final int status;
    private final String title;

    ProblemType(String code, int status, String title) {
        this.code = code;
        this.status = status;
        this.title = title;
    }

    public String uri() {
        return PREFIX + code;
    }

    public String code() {
        return code;
    }

    public int status() {
        return status;
    }

    public String title() {
        return title;
    }

    /**
     * Finds the problem type of an HTTP status.
     *
     * @param status the HTTP status
     * @return the type; 500 for any status without its own type
     */
    public static ProblemType ofStatus(int status) {
        for (ProblemType type : values()) {
            if (type.status == status) {
                return type;
            }
        }
        return status >= 400 && status < 500 ? BAD_REQUEST : INTERNAL_SERVER_ERROR;
    }
}
