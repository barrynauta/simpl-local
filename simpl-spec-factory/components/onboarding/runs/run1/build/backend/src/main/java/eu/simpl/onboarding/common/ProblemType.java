package eu.simpl.onboarding.common;

import org.springframework.http.HttpStatus;

/** The closed list of problem types of decision D4, plus methodNotAllowed for 405 (not in D4, see BUILD-LOG). */
public enum ProblemType {
    INVALID_INPUT("invalidInput", HttpStatus.BAD_REQUEST, "Invalid input"),
    PRECONDITION_NOT_MET("preconditionNotMet", HttpStatus.BAD_REQUEST, "Precondition not met"),
    AUTHENTICATION_REQUIRED("authenticationRequired", HttpStatus.UNAUTHORIZED, "Authentication required"),
    ACCESS_DENIED("accessDenied", HttpStatus.FORBIDDEN, "Access denied"),
    FEATURE_DISABLED("featureDisabled", HttpStatus.FORBIDDEN, "Feature disabled"),
    RESOURCE_NOT_FOUND("resourceNotFound", HttpStatus.NOT_FOUND, "Resource not found"),
    METHOD_NOT_ALLOWED("methodNotAllowed", HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed"),
    NOT_ACCEPTABLE("notAcceptable", HttpStatus.NOT_ACCEPTABLE, "Not acceptable"),
    INVALID_STATE("invalidState", HttpStatus.CONFLICT, "Invalid state"),
    DUPLICATE_RESOURCE("duplicateResource", HttpStatus.CONFLICT, "Duplicate resource"),
    RESOURCE_IN_USE("resourceInUse", HttpStatus.CONFLICT, "Resource in use"),
    LIMIT_REACHED("limitReached", HttpStatus.CONFLICT, "Limit reached"),
    AUTHENTICATION_METHOD_NOT_ALLOWED(
            "authenticationMethodNotAllowed", HttpStatus.CONFLICT, "Authentication method not allowed"),
    PAYLOAD_TOO_LARGE("payloadTooLarge", HttpStatus.CONTENT_TOO_LARGE, "Payload too large"),
    UNSUPPORTED_MEDIA_TYPE("unsupportedMediaType", HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type"),
    INTERNAL_ERROR("internalError", HttpStatus.INTERNAL_SERVER_ERROR, "Internal error"),
    DEPENDENCY_UNAVAILABLE("dependencyUnavailable", HttpStatus.SERVICE_UNAVAILABLE, "Dependency unavailable"),
    DEPENDENCY_TIMEOUT("dependencyTimeout", HttpStatus.GATEWAY_TIMEOUT, "Dependency timeout");

    public static final String PREFIX = "urn:problem-type:simpl:onboarding:";

    private final String code;
    private final HttpStatus status;
    private final String title;

    ProblemType(String code, HttpStatus status, String title) {
        this.code = code;
        this.status = status;
        this.title = title;
    }

    public String uri() {
        return PREFIX + code;
    }

    public HttpStatus status() {
        return status;
    }

    public String title() {
        return title;
    }
}
