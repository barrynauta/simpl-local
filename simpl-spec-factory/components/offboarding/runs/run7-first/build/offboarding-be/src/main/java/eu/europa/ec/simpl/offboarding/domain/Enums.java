package eu.europa.ec.simpl.offboarding.domain;

/** Enumerations of the decided contract (glossary terms). */
public final class Enums {
    private Enums() {}

    /** The two checks of an off-boarding attempt. */
    public enum CheckType {
        ACTIVE_CONTRACTS,
        ACTIVE_RESOURCE_DESCRIPTIONS
    }

    /** The outcome of one check. */
    public enum Outcome {
        PASSED,
        FAILED,
        NOT_POSSIBLE,
        NOT_APPLICABLE
    }

    /** The result of an off-boarding attempt; VOID is a closed start entry that is not an attempt. */
    public enum Result {
        COMPLETED,
        FORCED,
        STOPPED,
        INTERRUPTED,
        VOID
    }

    /** The participant status kept by the Identity Provider. */
    public enum ParticipantStatus {
        ACTIVE,
        OFFBOARDING,
        OFFBOARDED
    }

    /** The state of a forced off-boarding request. */
    public enum RequestState {
        PENDING,
        CONFIRMED,
        CANCELLED,
        EXPIRED
    }

    /** The notification state of an attempt, read from its outbox entry. */
    public enum NotificationState {
        NOT_APPLICABLE,
        QUEUED,
        SENT,
        NO_ADDRESS
    }

    /** The credential status of the Identity Provider. */
    public enum CredentialStatus {
        VALID,
        SUSPENDED,
        REVOKED,
        EXPIRED
    }
}
