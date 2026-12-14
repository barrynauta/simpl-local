package eu.europa.ec.simpl.offboarding.domain;

/**
 * The problem types of the Offboarding API (RFC 9457, exactly the members of D4). The URN is
 * {@code urn:problem-type:simpl:offboarding:} plus the lowerCamelCase suffix.
 */
public enum ProblemType {
    INVALID_INPUT("invalidInput", "Invalid input", 400),
    AUTHENTICATION_REQUIRED("authenticationRequired", "Authentication required", 401),
    ACCESS_DENIED("accessDenied", "Access denied", 403),
    RESOURCE_NOT_FOUND("resourceNotFound", "Resource not found", 404),
    NOT_ACCEPTABLE("notAcceptable", "Not acceptable", 406),
    METHOD_NOT_ALLOWED("methodNotAllowed", "Method not allowed", 405),
    INVALID_STATE("invalidState", "Invalid state", 409),
    RESOURCE_IN_USE("resourceInUse", "Resource in use", 409),
    SAME_OPERATOR("sameOperator", "Same operator", 409),
    PAYLOAD_TOO_LARGE("payloadTooLarge", "Payload too large", 413),
    UNSUPPORTED_MEDIA_TYPE("unsupportedMediaType", "Unsupported media type", 415),
    INTERNAL_ERROR("internalError", "Internal error", 500),
    DEPENDENCY_UNAVAILABLE("dependencyUnavailable", "Dependency unavailable", 503);

    private final String suffix;
    private final String title;
    private final int status;

    ProblemType(String suffix, String title, int status) {
        this.suffix = suffix;
        this.title = title;
        this.status = status;
    }

    public String suffix() {
        return suffix;
    }

    public String title() {
        return title;
    }

    public int status() {
        return status;
    }

    public String urn() {
        return "urn:problem-type:simpl:offboarding:" + suffix;
    }
}
