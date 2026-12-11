package eu.europa.ec.simpl.offboarding.web;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The paths and methods the contract declares (A31, D142, D153). */
public final class Routes {
    public record Route(Pattern pattern, Set<String> methods, String allow) {}

    public record Match(Route route, String participantId, String secondId) {}

    public static final String OPENAPI_PATH = "/v1/openapi.yaml";
    private static final String P = "/v1/participants/([^/]*)";
    static final Route OFFBOARDINGS = new Route(Pattern.compile("^" + P + "/offboardings$"), Set.of("POST"), "POST");
    static final Route OFFBOARDING =
            new Route(Pattern.compile("^" + P + "/offboardings/([^/]*)$"), Set.of("GET"), "GET");
    static final Route FORCED =
            new Route(Pattern.compile("^" + P + "/forcedOffboardingRequests$"), Set.of("GET", "POST"), "GET, POST");
    static final Route CONFIRM = new Route(
            Pattern.compile("^" + P + "/forcedOffboardingRequests/([^/]*)/confirmation$"), Set.of("POST"), "POST");
    static final Route CANCEL = new Route(
            Pattern.compile("^" + P + "/forcedOffboardingRequests/([^/]*)/cancellation$"), Set.of("POST"), "POST");
    static final Route OPENAPI = new Route(Pattern.compile("^/v1/openapi\\.yaml$"), Set.of("GET"), "GET");
    private static final List<Route> ALL = List.of(OFFBOARDINGS, OFFBOARDING, FORCED, CONFIRM, CANCEL, OPENAPI);

    private Routes() {}

    public static Match match(String path) {
        for (Route r : ALL) {
            Matcher m = r.pattern().matcher(path);
            if (m.matches()) {
                return new Match(r, m.groupCount() >= 1 ? m.group(1) : null, m.groupCount() >= 2 ? m.group(2) : null);
            }
        }
        return null;
    }

    /** operationId for logs and metrics. */
    public static String operation(Match m, String method) {
        if (m == null) {
            return "unknown";
        }
        Route r = m.route();
        if (r == OFFBOARDINGS) {
            return "offboardParticipant";
        } else if (r == OFFBOARDING) {
            return "getOffboarding";
        } else if (r == FORCED) {
            return "GET".equals(method) ? "listForcedOffboardingRequests" : "createForcedOffboardingRequest";
        } else if (r == CONFIRM) {
            return "confirmForcedOffboardingRequest";
        } else if (r == CANCEL) {
            return "cancelForcedOffboardingRequest";
        }
        return "openapi";
    }

    public static boolean hasBody(Match m, String method) {
        return "POST".equals(method) && (m.route() == OFFBOARDINGS || m.route() == FORCED);
    }

    public static boolean isOpenApi(Match m) {
        return m != null && m.route() == OPENAPI;
    }
}
