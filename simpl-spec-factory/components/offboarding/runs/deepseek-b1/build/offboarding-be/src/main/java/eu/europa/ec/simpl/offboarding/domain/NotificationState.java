package eu.europa.ec.simpl.offboarding.domain;

/**
 * The e-mail state of an attempt (OB-R12). Read from the outbox entry, never stored in the attempt
 * record.
 */
public enum NotificationState {
    NOT_APPLICABLE,
    QUEUED,
    SENT,
    NO_ADDRESS
}
