package eu.europa.ec.simpl.offboarding.web;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The route table of the published API (D120): path pattern, allowed methods, operation per method. */
public record Route(Pattern path, Map<String, String> operations, boolean bodyRequired) {

    private static final String SEGMENT = "([^/]+)";

    public static final List<Route> API = List.of(
            new Route(
                    Pattern.compile("/v1/participants/" + SEGMENT + "/offboardings"),
                    Map.of("POST", "offboardParticipant"),
                    true),
            new Route(
                    Pattern.compile("/v1/participants/" + SEGMENT + "/offboardings/" + SEGMENT),
                    Map.of("GET", "getOffboarding"),
                    false),
            new Route(
                    Pattern.compile("/v1/participants/" + SEGMENT + "/forcedOffboardingRequests"),
                    Map.of("GET", "listForcedOffboardingRequests", "POST", "createForcedOffboardingRequest"),
                    true),
            new Route(
                    Pattern.compile(
                            "/v1/participants/" + SEGMENT + "/forcedOffboardingRequests/" + SEGMENT + "/confirmation"),
                    Map.of("POST", "confirmForcedOffboardingRequest"),
                    false),
            new Route(
                    Pattern.compile(
                            "/v1/participants/" + SEGMENT + "/forcedOffboardingRequests/" + SEGMENT + "/cancellation"),
                    Map.of("POST", "cancelForcedOffboardingRequest"),
                    false));

    /** A matched route with its path segments. */
    public record Match(Route route, List<String> segments) {

        public String allow() {
            return String.join(
                    ", ", route.operations().keySet().stream().sorted().toList());
        }
    }

    public static Optional<Match> match(String path) {
        for (Route route : API) {
            Matcher m = route.path().matcher(path);
            if (m.matches()) {
                List<String> segments = new java.util.ArrayList<>();
                for (int i = 1; i <= m.groupCount(); i++) {
                    segments.add(m.group(i));
                }
                return Optional.of(new Match(route, segments));
            }
        }
        return Optional.empty();
    }
}
