package eu.simpl.offboarding.domain;

/** Problem types of offboarding-v1.yaml (D4 form, URN types). */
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

    private final String slug;
    private final String title;
    private final int status;

    ProblemType(String slug, String title, int status) {
        this.slug = slug;
        this.title = title;
        this.status = status;
    }

    public String uri() {
        return PREFIX + slug;
    }

    public String title() {
        return title;
    }

    public int status() {
        return status;
    }
}
