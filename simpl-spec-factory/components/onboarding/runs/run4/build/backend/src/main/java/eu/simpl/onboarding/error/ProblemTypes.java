package eu.simpl.onboarding.error;

import java.util.Map;

/**
 * Problem types as upstream (D4 settled, specs/api/CORRECTIONS.md): urn:problem-type:simpl:&lt;name&gt;.
 * 405 and 406 keep Spring's own answer without a type (D62 settled).
 */
public final class ProblemTypes {

    public static final String PREFIX = "urn:problem-type:simpl:";

    private record Type(String name, String title) {
    }

    private static final Map<Integer, Type> TYPES = Map.ofEntries(
            Map.entry(400, new Type("badRequest", "Bad request")),
            Map.entry(401, new Type("unauthorized", "Unauthorized")),
            Map.entry(403, new Type("forbidden", "Forbidden")),
            Map.entry(404, new Type("notFound", "Not Found")),
            Map.entry(409, new Type("conflict", "Conflict")),
            Map.entry(413, new Type("payloadTooLarge", "Payload too large")),
            Map.entry(415, new Type("unsupportedMediaType", "Unsupported media type")),
            Map.entry(422, new Type("unprocessableEntity", "Unprocessable entity")),
            Map.entry(500, new Type("internalServerError", "Internal server error")),
            Map.entry(502, new Type("badGateway", "Bad gateway")),
            Map.entry(503, new Type("serviceUnavailable", "Service unavailable")),
            Map.entry(504, new Type("gatewayTimeout", "Gateway timeout")));

    private ProblemTypes() {
    }

    /** The URN for a status, or null for statuses that keep the framework default (405, 406). */
    public static String typeFor(int status) {
        Type t = TYPES.get(status);
        if (t != null) {
            return PREFIX + t.name();
        }
        if (status == 405 || status == 406) {
            return null;
        }
        return PREFIX + (status >= 500 ? "internalServerError" : "badRequest");
    }

    public static String titleFor(int status) {
        Type t = TYPES.get(status);
        if (t != null) {
            return t.title();
        }
        return status >= 500 ? "Internal server error" : "Bad request";
    }
}
