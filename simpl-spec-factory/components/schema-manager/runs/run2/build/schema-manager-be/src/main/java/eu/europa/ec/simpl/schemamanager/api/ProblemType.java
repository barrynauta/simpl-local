package eu.europa.ec.simpl.schemamanager.api;

/** The problem types of the contract (RFC 9457), with their href, title and status. */
public enum ProblemType {
    BAD_REQUEST(
            "urn:problem-type:simpl:badRequest",
            "https://www.belgif.be/specification/rest/api-guide/problems/badRequest.html",
            "Bad Request",
            400),
    UNAUTHORIZED(
            "urn:problem-type:simpl:unauthorized",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/401",
            "Invalid or expired token",
            401),
    FORBIDDEN(
            "urn:problem-type:simpl:forbidden",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/403",
            "Forbidden",
            403),
    NOT_FOUND(
            "urn:problem-type:simpl:notFound",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/404",
            "Resource Not Found",
            404),
    IANA_NOT_FOUND(
            "urn:problem-type:iana:notFound",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/404",
            "Not Found",
            404),
    METHOD_NOT_ALLOWED(
            "urn:problem-type:simpl:methodNotAllowed",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/405",
            "Method Not Allowed",
            405),
    NOT_ACCEPTABLE(
            "urn:problem-type:simpl:notAcceptable",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/406",
            "Not Acceptable",
            406),
    CONFLICT(
            "urn:problem-type:simpl:conflict",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/409",
            "Conflict",
            409),
    UNSUPPORTED_MEDIA_TYPE(
            "urn:problem-type:simpl:unsupportedMediaType",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/415",
            "Unsupported Media Type",
            415),
    INTERNAL_SERVER_ERROR(
            "urn:problem-type:simpl:internalServerError",
            "https://www.belgif.be/specification/rest/api-guide/problems/internalServerError.html",
            "Internal Server Error",
            500);

    private final String type;
    private final String href;
    private final String title;
    private final int status;

    ProblemType(String type, String href, String title, int status) {
        this.type = type;
        this.href = href;
        this.title = title;
        this.status = status;
    }

    /** @return the problem type URN */
    public String type() {
        return type;
    }

    /** @return the documentation URL */
    public String href() {
        return href;
    }

    /** @return the title */
    public String title() {
        return title;
    }

    /** @return the HTTP status */
    public int status() {
        return status;
    }
}
