package eu.simpl.offboarding.web;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The operations of offboarding-v1.yaml by path template and method (for 405, metrics and logs). */
public final class OperationIds {

    private static final String SEG = "[^/]+";

    /** A path template with its declared methods and operation ids. */
    record Route(Pattern pattern, Set<String> methods, String getOp, String postOp) {
    }

    static final List<Route> ROUTES = List.of(
            new Route(Pattern.compile("^/v1/participants/(" + SEG + ")/offboardings$"), Set.of("POST"),
                    null, "offboardParticipant"),
            new Route(Pattern.compile("^/v1/participants/(" + SEG + ")/offboardings/" + SEG + "$"), Set.of("GET"),
                    "getOffboarding", null),
            new Route(Pattern.compile("^/v1/participants/(" + SEG + ")/forcedOffboardingRequests$"),
                    Set.of("GET", "POST"), "listForcedOffboardingRequests", "createForcedOffboardingRequest"),
            new Route(Pattern.compile("^/v1/participants/(" + SEG + ")/forcedOffboardingRequests/" + SEG
                    + "/confirmation$"), Set.of("POST"), null, "confirmForcedOffboardingRequest"),
            new Route(Pattern.compile("^/v1/participants/(" + SEG + ")/forcedOffboardingRequests/" + SEG
                    + "/cancellation$"), Set.of("POST"), null, "cancelForcedOffboardingRequest"),
            new Route(Pattern.compile("^/v1/openapi\\.yaml$"), Set.of("GET"), "openapi", null));

    private OperationIds() {
    }

    static Route route(String path) {
        if (path == null) {
            return null;
        }
        for (Route r : ROUTES) {
            if (r.pattern().matcher(path).matches()) {
                return r;
            }
        }
        return null;
    }

    /** The operation id of a call, or 'unknown'. */
    public static String of(String method, String path) {
        Route r = route(path);
        if (r == null || !r.methods().contains(method)) {
            return "unknown";
        }
        String op = "GET".equals(method) ? r.getOp() : r.postOp();
        return op == null ? "unknown" : op;
    }

    /** The participantId segment of a path, or null. */
    public static String participantId(String path) {
        Route r = route(path);
        if (r == null) {
            return null;
        }
        Matcher m = r.pattern().matcher(path);
        return m.matches() && m.groupCount() >= 1 ? m.group(1) : null;
    }
}
