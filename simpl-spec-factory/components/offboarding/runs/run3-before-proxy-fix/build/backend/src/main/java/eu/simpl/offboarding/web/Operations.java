package eu.simpl.offboarding.web;

import java.util.Set;
import java.util.regex.Pattern;

/** The paths of the contract and the methods each one declares (A31). */
public final class Operations {
    private static final String SEG = "[^/]+";
    private static final Pattern OFFBOARDINGS = Pattern.compile("^/v1/participants/" + SEG + "/offboardings/?$");
    private static final Pattern OFFBOARDING = Pattern.compile("^/v1/participants/" + SEG + "/offboardings/" + SEG + "/?$");
    private static final Pattern FORCED = Pattern.compile("^/v1/participants/" + SEG + "/forcedOffboardingRequests/?$");
    private static final Pattern CONFIRM = Pattern.compile(
            "^/v1/participants/" + SEG + "/forcedOffboardingRequests/" + SEG + "/confirmation/?$");
    private static final Pattern CANCEL = Pattern.compile(
            "^/v1/participants/" + SEG + "/forcedOffboardingRequests/" + SEG + "/cancellation/?$");

    private Operations() {
    }

    /** The methods the path declares, or null when the path is not part of the contract. */
    public static Set<String> allowed(String path) {
        if (OFFBOARDINGS.matcher(path).matches() || CONFIRM.matcher(path).matches()
                || CANCEL.matcher(path).matches()) {
            return Set.of("POST");
        }
        if (OFFBOARDING.matcher(path).matches()) {
            return Set.of("GET");
        }
        if (FORCED.matcher(path).matches()) {
            return Set.of("GET", "POST");
        }
        return null;
    }

    public static String operationId(String method, String path) {
        if (OFFBOARDINGS.matcher(path).matches()) {
            return "offboardParticipant";
        }
        if (OFFBOARDING.matcher(path).matches()) {
            return "getOffboarding";
        }
        if (FORCED.matcher(path).matches()) {
            return "GET".equals(method) ? "listForcedOffboardingRequests" : "createForcedOffboardingRequest";
        }
        if (CONFIRM.matcher(path).matches()) {
            return "confirmForcedOffboardingRequest";
        }
        if (CANCEL.matcher(path).matches()) {
            return "cancelForcedOffboardingRequest";
        }
        return "unknown";
    }
}
