package eu.simpl.contract.common;

import org.springframework.http.HttpStatus;

/** The problem types of decision D27, one per HTTP status this component answers. */
public enum ErrorCode {
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "badRequest", "Bad Request"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "unauthorized", "Unauthorized"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "forbidden", "Forbidden"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "notFound", "Not Found"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "methodNotAllowed", "Method Not Allowed"),
    NOT_ACCEPTABLE(HttpStatus.NOT_ACCEPTABLE, "notAcceptable", "Not Acceptable"),
    CONFLICT(HttpStatus.CONFLICT, "conflict", "Conflict"),
    PAYLOAD_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "payloadTooLarge", "Payload Too Large"),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "unsupportedMediaType", "Unsupported Media Type"),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "internalServerError", "Internal Server Error");

    public static final String TYPE_PREFIX = "urn:problem-type:simpl:";

    private final HttpStatus status;
    private final String typeName;
    private final String title;

    ErrorCode(HttpStatus status, String typeName, String title) {
        this.status = status;
        this.typeName = typeName;
        this.title = title;
    }

    public HttpStatus status() {
        return status;
    }

    public String type() {
        return TYPE_PREFIX + typeName;
    }

    public String title() {
        return title;
    }
}
