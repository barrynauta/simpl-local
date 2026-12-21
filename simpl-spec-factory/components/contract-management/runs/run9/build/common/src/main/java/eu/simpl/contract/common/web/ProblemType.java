package eu.simpl.contract.common.web;

/** The problem types of decision D27, written as urn:problem-type:simpl:&lt;slug&gt;. */
public enum ProblemType {
    BAD_REQUEST(400, "badRequest", "Bad Request"),
    UNAUTHORIZED(401, "unauthorized", "Unauthorized"),
    FORBIDDEN(403, "forbidden", "Forbidden"),
    NOT_FOUND(404, "notFound", "Not Found"),
    METHOD_NOT_ALLOWED(405, "methodNotAllowed", "Method Not Allowed"),
    NOT_ACCEPTABLE(406, "notAcceptable", "Not Acceptable"),
    CONFLICT(409, "conflict", "Conflict"),
    PAYLOAD_TOO_LARGE(413, "payloadTooLarge", "Payload Too Large"),
    UNSUPPORTED_MEDIA_TYPE(415, "unsupportedMediaType", "Unsupported Media Type"),
    INTERNAL_SERVER_ERROR(500, "internalServerError", "Internal Server Error");

    public static final String PREFIX = "urn:problem-type:simpl:";

    private final int status;
    private final String slug;
    private final String title;

    ProblemType(int status, String slug, String title) {
        this.status = status;
        this.slug = slug;
        this.title = title;
    }

    public int status() {
        return status;
    }

    public String uri() {
        return PREFIX + slug;
    }

    public String title() {
        return title;
    }
}
