package eu.europa.ec.simpl.onboarding.web;

import java.net.URI;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/** Maps an HTTP status to the upstream problem type URN and title (D4 as settled, CORRECTIONS.md). */
public final class ProblemTypes {

    public static final String PREFIX = "urn:problem-type:simpl:";

    private static final Map<Integer, String> NAMES = Map.ofEntries(
            Map.entry(400, "badRequest"),
            Map.entry(401, "unauthorized"),
            Map.entry(403, "forbidden"),
            Map.entry(404, "notFound"),
            Map.entry(409, "conflict"),
            Map.entry(413, "payloadTooLarge"),
            Map.entry(415, "unsupportedMediaType"),
            Map.entry(422, "unprocessableEntity"),
            Map.entry(500, "internalServerError"),
            Map.entry(502, "badGateway"),
            Map.entry(503, "serviceUnavailable"),
            Map.entry(504, "gatewayTimeout"));

    private ProblemTypes() {}

    /** The problem type URN for a status; null for statuses Spring answers on its own (405, 406: D62). */
    public static URI typeFor(HttpStatusCode status) {
        String name = NAMES.get(status.value());
        return name == null ? null : URI.create(PREFIX + name);
    }

    public static String titleFor(HttpStatusCode status) {
        HttpStatus resolved = HttpStatus.resolve(status.value());
        return resolved == null ? "Error" : resolved.getReasonPhrase();
    }
}
