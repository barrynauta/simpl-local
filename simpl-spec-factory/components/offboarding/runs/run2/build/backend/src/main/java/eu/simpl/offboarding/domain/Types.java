package eu.simpl.offboarding.domain;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Value types of the off-boarding domain (glossary terms, ARCHITECTURE.md section 7). */
public final class Types {

    private Types() {
    }

    /** Participant status (AD-02). */
    public enum ParticipantStatus { ACTIVE, OFFBOARDING, OFFBOARDED }

    /** Credential status as published by the Identity Provider. */
    public enum CredentialStatus { VALID, EXPIRED, REVOKED, SUSPENDED }

    /** Participant roles (AD-22). */
    public enum ParticipantRole { PROVIDER, CONSUMER }

    /** The two checks. */
    public enum CheckType { ACTIVE_CONTRACTS, ACTIVE_RESOURCE_DESCRIPTIONS }

    /** Check outcome. */
    public enum Outcome { PASSED, FAILED, NOT_POSSIBLE, NOT_APPLICABLE }

    /** Result of an off-boarding attempt. */
    public enum Result { COMPLETED, FORCED, STOPPED, INTERRUPTED }

    /** Notification state of an attempt (AD-13). */
    public enum NotificationState { NOT_APPLICABLE, QUEUED, SENT, NO_ADDRESS }

    /** Forced off-boarding request state (AD-20, D112). */
    public enum ForcedRequestState { PENDING, CONFIRMED, CANCELLED, EXPIRED }

    /** An agent of a participant (ParticipantAgent). */
    public record Agent(String tier2Fqdn, String credentialId, CredentialStatus credentialStatus) {
    }

    /** The participant as read from the Identity Provider. */
    public record Participant(UUID id, String organization, String applicantEmail, boolean isAuthority,
                              ParticipantStatus status, Set<ParticipantRole> roles, List<Agent> agents) {
    }

    /** A credential as listed by the Identity Provider. */
    public record Credential(String credentialId, CredentialStatus status) {
    }

    /** Outcome of one check; activeCount only with FAILED. */
    public record CheckOutcome(CheckType check, Outcome outcome, Integer activeCount) {
        public CheckOutcome {
            if (outcome == Outcome.FAILED && (activeCount == null || activeCount < 1)) {
                throw new IllegalArgumentException("FAILED needs an activeCount of at least 1");
            }
            if (outcome != Outcome.FAILED) {
                activeCount = null;
            }
        }

        public static CheckOutcome of(CheckType check, Outcome outcome) {
            return new CheckOutcome(check, outcome, null);
        }

        public static CheckOutcome failed(CheckType check, int count) {
            return new CheckOutcome(check, Outcome.FAILED, count);
        }
    }

    /** Summary of the forced request kept with a FORCED attempt. */
    public record ForcedSummary(UUID id, String requestedBy, String confirmedBy, String reason) {
    }
}
