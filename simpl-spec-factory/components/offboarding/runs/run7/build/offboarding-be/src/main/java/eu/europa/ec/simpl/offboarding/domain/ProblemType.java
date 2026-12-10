package eu.europa.ec.simpl.offboarding.domain;

/** The problem types of offboarding-v1.yaml with their status and fixed title. */
public enum ProblemType {
    INVALID_INPUT("invalidInput", 400, "Invalid input"),
    AUTHENTICATION_REQUIRED("authenticationRequired", 401, "Authentication required"),
    ACCESS_DENIED("accessDenied", 403, "Access denied"),
    RESOURCE_NOT_FOUND("resourceNotFound", 404, "Resource not found"),
    METHOD_NOT_ALLOWED("methodNotAllowed", 405, "Method not allowed"),
    NOT_ACCEPTABLE("notAcceptable", 406, "Not acceptable"),
    INVALID_STATE("invalidState", 409, "Invalid state"),
    RESOURCE_IN_USE("resourceInUse", 409, "Resource in use"),
    SAME_OPERATOR("sameOperator", 409, "Same operator"),
    PAYLOAD_TOO_LARGE("payloadTooLarge", 413, "Payload too large"),
    UNSUPPORTED_MEDIA_TYPE("unsupportedMediaType", 415, "Unsupported media type"),
    INTERNAL_ERROR("internalError", 500, "Internal error"),
    DEPENDENCY_UNAVAILABLE("dependencyUnavailable", 503, "Dependency unavailable");

    public static final String PREFIX = "urn:problem-type:simpl:offboarding:";

    private final String code;
    private final int status;
    private final String title;

    ProblemType(String code, int status, String title) {
        this.code = code;
        this.status = status;
        this.title = title;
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

    public String uri() {
        return PREFIX + code;
    }
}
