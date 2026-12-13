package eu.europa.ec.simpl.schemamanager.domain;

/** The problem types of the contract (RFC 9457), with their title, documentation link and status. */
public enum ProblemType {
    BAD_REQUEST(
            "urn:problem-type:simpl:badRequest",
            "Bad Request",
            "https://www.belgif.be/specification/rest/api-guide/problems/badRequest.html",
            400),
    UNAUTHORIZED(
            "urn:problem-type:simpl:unauthorized",
            "Invalid or expired token",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/401",
            401),
    FORBIDDEN(
            "urn:problem-type:simpl:forbidden",
            "Forbidden",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/403",
            403),
    NOT_FOUND(
            "urn:problem-type:simpl:notFound",
            "Resource Not Found",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/404",
            404),
    IANA_NOT_FOUND(
            "urn:problem-type:iana:notFound",
            "Not Found",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/404",
            404),
    METHOD_NOT_ALLOWED(
            "urn:problem-type:simpl:methodNotAllowed",
            "Method Not Allowed",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/405",
            405),
    NOT_ACCEPTABLE(
            "urn:problem-type:simpl:notAcceptable",
            "Not Acceptable",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/406",
            406),
    CONFLICT(
            "urn:problem-type:simpl:conflict",
            "Conflict",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/409",
            409),
    PAYLOAD_TOO_LARGE(
            "urn:problem-type:simpl:payloadTooLarge",
            "Payload Too Large",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/413",
            413),
    UNSUPPORTED_MEDIA_TYPE(
            "urn:problem-type:simpl:unsupportedMediaType",
            "Unsupported Media Type",
            "https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status/415",
            415),
    INTERNAL_SERVER_ERROR(
            "urn:problem-type:simpl:internalServerError",
            "Internal Server Error",
            "https://www.belgif.be/specification/rest/api-guide/problems/internalServerError.html",
            500),
    SERVICE_UNAVAILABLE(
            "urn:problem-type:simpl:serviceUnavailable",
            "Service Unavailable",
            "https://www.belgif.be/specification/rest/api-guide/problems/serviceUnavailable.html",
            503);

    private final String type;
    private final String title;
    private final String href;
    private final int status;

    ProblemType(String type, String title, String href, int status) {
        this.type = type;
        this.title = title;
        this.href = href;
        this.status = status;
    }

    public String type() {
        return type;
    }

    public String title() {
        return title;
    }

    public String href() {
        return href;
    }

    public int status() {
        return status;
    }
}
