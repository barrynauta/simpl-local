package eu.simpl.offboarding.domain;

/** Value types of the conceptual model (ARCHITECTURE.md section 7, glossary). */
public final class Types {
    private Types() {
    }

    /** Participant status (AD-02). */
    public enum ParticipantStatus { ACTIVE, OFFBOARDING, OFFBOARDED }

    /** Result of an off-boarding attempt. */
    public enum Result { COMPLETED, STOPPED, INTERRUPTED, FORCED }

    /** The two checks. */
    public enum Check { ACTIVE_CONTRACTS, ACTIVE_RESOURCE_DESCRIPTIONS }

    /** Outcome of one check. */
    public enum Outcome { PASSED, FAILED, NOT_POSSIBLE, NOT_APPLICABLE }

    /** Status of a Tier 2 credential. */
    public enum CredentialStatus { VALID, SUSPENDED, REVOKED, EXPIRED }

    /** State of a forced off-boarding request. */
    public enum RequestState { PENDING, CONFIRMED, CANCELLED, EXPIRED }

    /** State of the e-mail notice of an attempt. */
    public enum NotificationState { NOT_APPLICABLE, QUEUED, SENT, NO_ADDRESS }

    /** Participant roles derived by the Identity Provider (AD-22). */
    public enum ParticipantRole { PROVIDER, CONSUMER }
}
