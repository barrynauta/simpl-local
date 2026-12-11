package eu.europa.ec.simpl.onboarding.error;

import org.springframework.http.HttpStatus;

/** Problem types of the error answers, as upstream names them (D4 as settled): urn:problem-type:simpl:&lt;name&gt;. */
public enum ProblemType {
    BAD_REQUEST("badRequest", HttpStatus.BAD_REQUEST, "Bad Request"),
    UNAUTHORIZED("unauthorized", HttpStatus.UNAUTHORIZED, "Unauthorized"),
    FORBIDDEN("forbidden", HttpStatus.FORBIDDEN, "Forbidden"),
    NOT_FOUND("notFound", HttpStatus.NOT_FOUND, "Not Found"),
    CONFLICT("conflict", HttpStatus.CONFLICT, "Conflict"),
    PAYLOAD_TOO_LARGE("payloadTooLarge", HttpStatus.PAYLOAD_TOO_LARGE, "Payload Too Large"),
    UNPROCESSABLE_ENTITY("unprocessableEntity", HttpStatus.UNPROCESSABLE_CONTENT, "Unprocessable Entity"),
    MIME_TYPE_NOT_SUPPORTED("mimeTypeNotSupported", HttpStatus.UNPROCESSABLE_CONTENT, "Mime type not supported"),
    INTERNAL_SERVER_ERROR("internalServerError", HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error"),
    SERVICE_UNAVAILABLE("serviceUnavailable", HttpStatus.SERVICE_UNAVAILABLE, "Service Unavailable"),
    GATEWAY_TIMEOUT("gatewayTimeout", HttpStatus.GATEWAY_TIMEOUT, "Gateway Timeout");

    public static final String PREFIX = "urn:problem-type:simpl:";

    private final String code;
    private final HttpStatus status;
    private final String defaultTitle;

    ProblemType(String code, HttpStatus status, String defaultTitle) {
        this.code = code;
        this.status = status;
        this.defaultTitle = defaultTitle;
    }

    public String uri() {
        return PREFIX + code;
    }

    public HttpStatus status() {
        return status;
    }

    public String defaultTitle() {
        return defaultTitle;
    }

    /**
     * Maps an HTTP status to the problem type used for it.
     *
     * @param status any HTTP status code
     * @return the matching type, INTERNAL_SERVER_ERROR for unknown 5xx and BAD_REQUEST for unknown 4xx
     */
    public static ProblemType forStatus(int status) {
        for (ProblemType t : values()) {
            if (t.status.value() == status && t != MIME_TYPE_NOT_SUPPORTED) {
                return t;
            }
        }
        return status >= 500 ? INTERNAL_SERVER_ERROR : BAD_REQUEST;
    }
}
