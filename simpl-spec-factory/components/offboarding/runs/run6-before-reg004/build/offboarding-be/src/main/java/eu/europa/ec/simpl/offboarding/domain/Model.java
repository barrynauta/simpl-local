package eu.europa.ec.simpl.offboarding.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Set;

/** Domain types (CDM of ARCHITECTURE.md section 7, names of offboarding-v1.yaml). */
public final class Model {
    private Model() {}

    public enum ParticipantStatus {
        ACTIVE,
        OFFBOARDING,
        OFFBOARDED
    }

    public enum Result {
        COMPLETED,
        FORCED,
        STOPPED,
        INTERRUPTED
    }

    public enum Check {
        ACTIVE_CONTRACTS,
        ACTIVE_RESOURCE_DESCRIPTIONS
    }

    public enum Outcome {
        PASSED,
        FAILED,
        NOT_POSSIBLE,
        NOT_APPLICABLE
    }

    public enum NotificationState {
        NOT_APPLICABLE,
        QUEUED,
        SENT,
        NO_ADDRESS
    }

    public enum RequestState {
        PENDING,
        CONFIRMED,
        CANCELLED,
        EXPIRED
    }

    /** ParticipantAgent: an agent with its Tier 2 FQDN and the status of its latest credential. */
    public record Agent(String tier2Fqdn, String credentialId, String credentialStatus) {}

    /** Participant as read from the Identity Provider (getParticipant). */
    public record Participant(
            String id,
            String organization,
            String applicantEmail,
            boolean isAuthority,
            ParticipantStatus status,
            Set<String> participantRoles,
            List<Agent> agents) {
        public boolean isProvider() {
            return participantRoles.contains("PROVIDER");
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CheckOutcome(Check check, Outcome outcome, Integer activeCount) {
        public static CheckOutcome of(Check check, Outcome outcome) {
            return new CheckOutcome(check, outcome, null);
        }

        public static CheckOutcome failed(Check check, int count) {
            return new CheckOutcome(check, Outcome.FAILED, count);
        }
    }

    public record ForcedSummary(String id, String requestedBy, String confirmedBy, String reason) {}

    /** Counts of the change phase. */
    public record Counts(
            int revokedCredentials,
            int failedRevocations,
            int disabledAccounts,
            List<String> disabledUserIds,
            int failedAccounts) {
        public static Counts zero() {
            return new Counts(0, 0, 0, List.of(), 0);
        }
    }
}
