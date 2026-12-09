package eu.europa.ec.simpl.offboarding.web;

/** The problem types of offboarding-v1.yaml with their fixed titles and statuses. */
public enum ProblemType {
    INVALID_INPUT("invalidInput", "Invalid input", 400),
    AUTHENTICATION_REQUIRED("authenticationRequired", "Authentication required", 401),
    ACCESS_DENIED("accessDenied", "Access denied", 403),
    RESOURCE_NOT_FOUND("resourceNotFound", "Resource not found", 404),
    METHOD_NOT_ALLOWED("methodNotAllowed", "Method not allowed", 405),
    NOT_ACCEPTABLE("notAcceptable", "Not acceptable", 406),
    INVALID_STATE("invalidState", "Invalid state", 409),
    RESOURCE_IN_USE("resourceInUse", "Resource in use", 409),
    SAME_OPERATOR("sameOperator", "Same operator", 409),
    PAYLOAD_TOO_LARGE("payloadTooLarge", "Payload too large", 413),
    UNSUPPORTED_MEDIA_TYPE("unsupportedMediaType", "Unsupported media type", 415),
    INTERNAL_ERROR("internalError", "Internal error", 500),
    DEPENDENCY_UNAVAILABLE("dependencyUnavailable", "Dependency unavailable", 503);

    public static final String PREFIX = "urn:problem-type:simpl:offboarding:";
    private final String code;
    private final String title;
    private final int status;

    ProblemType(String code, String title, int status) {
        this.code = code;
        this.title = title;
        this.status = status;
    }

    public String code() {
        return code;
    }

    public String uri() {
        return PREFIX + code;
    }

    public String title() {
        return title;
    }

    public int status() {
        return status;
    }
}
