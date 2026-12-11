package eu.europa.ec.simpl.offboarding.web;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The paths of offboarding-v1.yaml with their declared methods and operation ids (D142). */
public final class Routes {
    private static final String SEG = "([^/]+)";
    private static final String BASE = "^/v1/participants/" + SEG;

    /** One declared path. */
    public record Route(Pattern pattern, Set<String> methods, String getOperation, String postOperation, boolean body) {
        public String operation(String method) {
            return "GET".equals(method) ? getOperation : postOperation;
        }

        public String allow() {
            return String.join(", ", methods.stream().sorted().toList());
        }
    }

    /** A request matched to a route: its path segments. */
    public record Match(Route route, List<String> ids) {}

    static final List<Route> ROUTES = List.of(
            new Route(Pattern.compile(BASE + "/offboardings$"), Set.of("POST"), null, "offboardParticipant", true),
            new Route(
                    Pattern.compile(BASE + "/offboardings/" + SEG + "$"), Set.of("GET"), "getOffboarding", null, false),
            new Route(
                    Pattern.compile(BASE + "/forcedOffboardingRequests$"),
                    Set.of("GET", "POST"),
                    "listForcedOffboardingRequests",
                    "createForcedOffboardingRequest",
                    true),
            new Route(
                    Pattern.compile(BASE + "/forcedOffboardingRequests/" + SEG + "/confirmation$"),
                    Set.of("POST"),
                    null,
                    "confirmForcedOffboardingRequest",
                    false),
            new Route(
                    Pattern.compile(BASE + "/forcedOffboardingRequests/" + SEG + "/cancellation$"),
                    Set.of("POST"),
                    null,
                    "cancelForcedOffboardingRequest",
                    false));

    private Routes() {}

    public static Optional<Match> match(String path) {
        for (Route route : ROUTES) {
            Matcher m = route.pattern().matcher(path);
            if (m.matches()) {
                List<String> ids = m.groupCount() == 1 ? List.of(m.group(1)) : List.of(m.group(1), m.group(2));
                return Optional.of(new Match(route, ids));
            }
        }
        return Optional.empty();
    }

    /** The operation id for metrics and logs; 'unknown' for paths outside the contract. */
    public static String operation(String method, String path) {
        return match(path)
                .filter(m -> m.route().methods().contains(method))
                .map(m -> m.route().operation(method))
                .orElse("unknown");
    }
}
