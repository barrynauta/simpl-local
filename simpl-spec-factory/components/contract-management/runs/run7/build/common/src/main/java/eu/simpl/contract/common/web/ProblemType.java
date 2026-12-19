package eu.simpl.contract.common.web;

/** The problem types of decision D27. The type URI is urn:problem-type:simpl:&lt;code&gt;. */
public enum ProblemType {
    BAD_REQUEST("badRequest", 400, "Bad Request"),
    UNAUTHORIZED("unauthorized", 401, "Unauthorized"),
    FORBIDDEN("forbidden", 403, "Forbidden"),
    NOT_FOUND("notFound", 404, "Not Found"),
    METHOD_NOT_ALLOWED("methodNotAllowed", 405, "Method Not Allowed"),
    NOT_ACCEPTABLE("notAcceptable", 406, "Not Acceptable"),
    CONFLICT("conflict", 409, "Conflict"),
    PAYLOAD_TOO_LARGE("payloadTooLarge", 413, "Payload Too Large"),
    UNSUPPORTED_MEDIA_TYPE("unsupportedMediaType", 415, "Unsupported Media Type"),
    INTERNAL_SERVER_ERROR("internalServerError", 500, "Internal Server Error");

    public static final String PREFIX = "urn:problem-type:simpl:";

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

    /** Reads the code from a problem type URN; a URN splits on ':'. */
    public static ProblemType fromUri(String uri) {
        if (uri == null || !uri.startsWith(PREFIX)) {
            return null;
        }
        String code = uri.substring(uri.lastIndexOf(':') + 1);
        for (ProblemType t : values()) {
            if (t.code.equals(code)) {
                return t;
            }
        }
        return null;
    }
}
