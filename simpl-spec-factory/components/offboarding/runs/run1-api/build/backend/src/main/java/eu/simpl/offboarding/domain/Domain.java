package eu.simpl.offboarding.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Domain types of the Offboarding service, named after the conceptual model (ARCHITECTURE.md section 7, D114). */
public final class Domain {
    private Domain() {
    }

    public enum ParticipantStatus { ACTIVE, OFFBOARDING, OFFBOARDED }

    public enum Result { COMPLETED, FORCED, STOPPED, INTERRUPTED }

    public enum Check { ACTIVE_CONTRACTS, ACTIVE_RESOURCE_DESCRIPTIONS }

    public enum Outcome { PASSED, FAILED, NOT_POSSIBLE, NOT_APPLICABLE }

    public enum NotificationState { NOT_APPLICABLE, QUEUED, SENT, NO_ADDRESS }

    public enum RequestState { PENDING, CONFIRMED, CANCELLED, EXPIRED }

    public enum CredentialStatus { VALID, SUSPENDED, REVOKED, EXPIRED }

    /** Outcome of one check; activeCount only with FAILED (OFFB-8/AC9). */
    public record CheckOutcome(Check check, Outcome outcome, Integer activeCount) {
        public static CheckOutcome of(Check check, Outcome outcome) {
            return new CheckOutcome(check, outcome, null);
        }

        public static CheckOutcome failed(Check check, int count) {
            return new CheckOutcome(check, Outcome.FAILED, count);
        }

        public boolean blocksNormal() {
            return outcome == Outcome.FAILED || outcome == Outcome.NOT_POSSIBLE;
        }
    }

    /** The agent of a participant as the Identity Provider lists it. */
    public record ParticipantAgent(String tier2Fqdn, String credentialId, CredentialStatus credentialStatus) {
    }

    /** The participant as read from the Identity Provider (getParticipant). */
    public record Participant(UUID id, String organization, String applicantEmail, Boolean isAuthority,
                              ParticipantStatus status, List<String> participantRoles,
                              List<ParticipantAgent> agents) {
        public boolean isProvider() {
            return participantRoles == null || participantRoles.isEmpty() || participantRoles.contains("PROVIDER");
        }
    }

    public record ForcedRequestSummary(UUID id, String requestedBy, String confirmedBy, String reason) {
    }

    /** One off-boarding attempt (API name Offboarding). */
    public record Offboarding(UUID id, UUID participantId, ParticipantStatus participantStatus, String requestedBy,
                              Instant requestedAt, Instant finishedAt, String reason, Result result,
                              List<CheckOutcome> checks, int revokedCredentials, int failedRevocations,
                              int disabledAccounts, List<String> disabledUserIds, int failedAccounts,
                              NotificationState notification, boolean recovered, ForcedRequestSummary forcedRequest) {
        public Offboarding withNotification(NotificationState n) {
            return new Offboarding(id, participantId, participantStatus, requestedBy, requestedAt, finishedAt, reason,
                    result, checks, revokedCredentials, failedRevocations, disabledAccounts, disabledUserIds,
                    failedAccounts, n, recovered, forcedRequest);
        }
    }

    public record ForcedOffboardingRequest(UUID id, UUID participantId, RequestState state, String reason,
                                           UUID basedOnOffboardingId, String requestedBy, Instant requestedAt,
                                           Instant expiresAt, String confirmedBy, UUID offboardingId,
                                           String cancelledBy) {
    }
}
