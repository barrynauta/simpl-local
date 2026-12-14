package eu.europa.ec.simpl.onboarding.web;

import org.springframework.http.HttpStatus;

/**
 * The one application exception: an HTTP status and the occurrence message. The exception handler turns it into an
 * RFC 9457 problem with type {@code urn:problem-type:simpl:<name>} (D4 as settled).
 */
public class ApiException extends RuntimeException {

    public static final String OPERATION_NOT_PERMITTED = "Operation not permitted";

    private final HttpStatus status;
    private final boolean messageAsTitle;

    public ApiException(HttpStatus status, String message) {
        this(status, message, false);
    }

    public ApiException(HttpStatus status, String message, boolean messageAsTitle) {
        super(message);
        this.status = status;
        this.messageAsTitle = messageAsTitle;
    }

    public HttpStatus getStatus() {
        return status;
    }

    /** True when the message is also the problem title (the two SIMPL-20249 messages, D4). */
    public boolean isMessageAsTitle() {
        return messageAsTitle;
    }

    public static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message);
    }

    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, message);
    }

    public static ApiException unauthorized(String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, message);
    }

    public static ApiException unprocessable(String message) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, message);
    }

    public static ApiException payloadTooLarge(String message) {
        return new ApiException(HttpStatus.CONTENT_TOO_LARGE, message);
    }

    public static ApiException unavailable(String message) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, message);
    }

    /** Illegal status move: 400 'Operation not permitted' (D7 as amended O52). */
    public static ApiException transitionForbidden() {
        return badRequest(OPERATION_NOT_PERMITTED);
    }

    /** Action not allowed in the current status: 409 'Operation not permitted' (D10). */
    public static ApiException invalidState() {
        return conflict(OPERATION_NOT_PERMITTED);
    }
}
