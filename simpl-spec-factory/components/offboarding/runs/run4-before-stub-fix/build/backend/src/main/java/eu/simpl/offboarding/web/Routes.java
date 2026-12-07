package eu.simpl.offboarding.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/** The paths and methods the contract declares (offboarding-v1.yaml); everything else is 404 or 405. */
public final class Routes {

    private static final Pattern UUID_TEXT = Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    /** One declared operation. */
    public record Operation(String id, boolean hasBody, boolean static_) {
    }

    /** A path template with its operations per method. */
    public record Route(String[] template, Map<String, Operation> operations) {
        public Operation operation(String method) {
            return operations.get(method);
        }

        public String allow() {
            return String.join(", ", operations.keySet());
        }
    }

    /** A matched route with the path variables. */
    public record Match(Route route, List<String[]> variables) {
        /** Null when every id is a UUID, else the problem detail. */
        public String uuidProblem() {
            for (String[] variable : variables) {
                if (!UUID_TEXT.matcher(variable[1]).matches()) {
                    return "Path parameter '" + variable[0] + "' must be a UUID";
                }
            }
            return null;
        }
    }

    private static final List<Route> ROUTES = List.of(
            route("v1/participants/{participantId}/offboardings", "POST", new Operation("offboardParticipant", true, false)),
            route("v1/participants/{participantId}/offboardings/{offboardingId}", "GET", new Operation("getOffboarding", false, false)),
            route("v1/participants/{participantId}/forcedOffboardingRequests",
                    "POST", new Operation("createForcedOffboardingRequest", true, false),
                    "GET", new Operation("listForcedOffboardingRequests", false, false)),
            route("v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/confirmation",
                    "POST", new Operation("confirmForcedOffboardingRequest", false, false)),
            route("v1/participants/{participantId}/forcedOffboardingRequests/{requestId}/cancellation",
                    "POST", new Operation("cancelForcedOffboardingRequest", false, false)),
            route("v1/openapi.yaml", "GET", new Operation("openapi", false, true)));

    private Routes() {
    }

    private static Route route(String template, Object... methodsAndOperations) {
        Map<String, Operation> operations = new LinkedHashMap<>();
        for (int i = 0; i < methodsAndOperations.length; i += 2) {
            operations.put((String) methodsAndOperations[i], (Operation) methodsAndOperations[i + 1]);
        }
        return new Route(template.split("/"), Map.copyOf(operations));
    }

    public static Optional<Match> match(String requestUri) {
        String path = requestUri.startsWith("/") ? requestUri.substring(1) : requestUri;
        String[] segments = path.split("/", -1);
        for (Route route : ROUTES) {
            List<String[]> variables = matchSegments(route.template(), segments);
            if (variables != null) {
                return Optional.of(new Match(route, variables));
            }
        }
        return Optional.empty();
    }

    private static List<String[]> matchSegments(String[] template, String[] segments) {
        if (template.length != segments.length) {
            return null;
        }
        List<String[]> variables = new ArrayList<>();
        for (int i = 0; i < template.length; i++) {
            String t = template[i];
            if (t.startsWith("{")) {
                if (segments[i].isEmpty()) {
                    return null;
                }
                variables.add(new String[] {t.substring(1, t.length() - 1), segments[i]});
            } else if (!t.equals(segments[i])) {
                return null;
            }
        }
        return variables;
    }
}
