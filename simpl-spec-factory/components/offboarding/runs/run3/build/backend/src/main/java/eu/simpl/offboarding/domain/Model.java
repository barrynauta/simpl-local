package eu.simpl.offboarding.domain;

import java.util.List;

/** Domain value types of the off-boarding (names from the glossary and ARCHITECTURE.md section 7). */
public final class Model {
    private Model() {
    }

    public enum ParticipantStatus { ACTIVE, OFFBOARDING, OFFBOARDED }

    public enum Result { COMPLETED, FORCED, STOPPED, INTERRUPTED }

    public enum Check { ACTIVE_CONTRACTS, ACTIVE_RESOURCE_DESCRIPTIONS }

    public enum Outcome { PASSED, FAILED, NOT_POSSIBLE, NOT_APPLICABLE }

    public enum RequestState { PENDING, CONFIRMED, CANCELLED, EXPIRED }

    public enum NotificationState { NOT_APPLICABLE, QUEUED, SENT, NO_ADDRESS }

    public enum CredentialStatus { VALID, SUSPENDED, REVOKED, EXPIRED }

    /** The outcome of one check; activeCount only with FAILED. */
    public record CheckOutcome(Check check, Outcome outcome, Integer activeCount) {
        public CheckOutcome {
            if (outcome == Outcome.FAILED && (activeCount == null || activeCount < 1)) {
                throw new IllegalArgumentException("FAILED needs an activeCount of at least 1");
            }
            if (outcome != Outcome.FAILED) {
                activeCount = null;
            }
        }

        public static CheckOutcome of(Check check, Outcome outcome) {
            return new CheckOutcome(check, outcome, null);
        }

        public static CheckOutcome failed(Check check, int count) {
            return new CheckOutcome(check, Outcome.FAILED, count);
        }
    }

    /** A participant agent as the Identity Provider lists it. */
    public record Agent(String tier2Fqdn, String credentialId, String credentialStatus) {
    }

    /** The participant as read from the Identity Provider (only the members the service uses). */
    public record Participant(String id, String organization, String applicantEmail, boolean authority,
                              ParticipantStatus status, List<String> roles, List<Agent> agents) {
        public boolean provider() {
            return roles == null || roles.isEmpty() || roles.contains("PROVIDER");
        }
    }

    /** The forced request summary recorded with a FORCED attempt. */
    public record ForcedSummary(String id, String requestedBy, String confirmedBy, String reason) {
    }

    /** True when any check stops the off-boarding (FAILED or NOT_POSSIBLE). */
    public static boolean anyStops(List<CheckOutcome> checks) {
        return checks.stream().anyMatch(c -> c.outcome() == Outcome.FAILED || c.outcome() == Outcome.NOT_POSSIBLE);
    }

    public static boolean anyFailed(List<CheckOutcome> checks) {
        return checks.stream().anyMatch(c -> c.outcome() == Outcome.FAILED);
    }

    /** F2: only a STOPPED attempt with at least one NOT_POSSIBLE check and no FAILED check can be forced. */
    public static boolean forceable(Result result, List<CheckOutcome> checks) {
        return result == Result.STOPPED && !anyFailed(checks)
                && checks.stream().anyMatch(c -> c.outcome() == Outcome.NOT_POSSIBLE);
    }
}
