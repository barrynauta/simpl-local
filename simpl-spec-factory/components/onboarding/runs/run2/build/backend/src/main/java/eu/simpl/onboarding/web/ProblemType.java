package eu.simpl.onboarding.web;

/** The problem types of decision D4 (plus methodNotAllowed of D62), each with its status and fixed English title. */
public enum ProblemType {
    INVALID_INPUT("invalidInput", 400, "Invalid input"),
    PRECONDITION_NOT_MET("preconditionNotMet", 400, "Precondition not met"),
    AUTHENTICATION_REQUIRED("authenticationRequired", 401, "Authentication required"),
    ACCESS_DENIED("accessDenied", 403, "Access denied"),
    FEATURE_DISABLED("featureDisabled", 403, "Feature disabled"),
    RESOURCE_NOT_FOUND("resourceNotFound", 404, "Resource not found"),
    METHOD_NOT_ALLOWED("methodNotAllowed", 405, "Method not allowed"),
    NOT_ACCEPTABLE("notAcceptable", 406, "Not acceptable"),
    INVALID_STATE("invalidState", 409, "Invalid state"),
    DUPLICATE_RESOURCE("duplicateResource", 409, "Duplicate resource"),
    RESOURCE_IN_USE("resourceInUse", 409, "Resource in use"),
    LIMIT_REACHED("limitReached", 409, "Limit reached"),
    AUTHENTICATION_METHOD_NOT_ALLOWED("authenticationMethodNotAllowed", 409, "Authentication method not allowed"),
    PAYLOAD_TOO_LARGE("payloadTooLarge", 413, "Payload too large"),
    UNSUPPORTED_MEDIA_TYPE("unsupportedMediaType", 415, "Unsupported media type"),
    INTERNAL_ERROR("internalError", 500, "Internal error"),
    DEPENDENCY_UNAVAILABLE("dependencyUnavailable", 503, "Dependency unavailable"),
    DEPENDENCY_TIMEOUT("dependencyTimeout", 504, "Dependency timeout");

    public static final String PREFIX = "urn:problem-type:simpl:onboarding:";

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
}
