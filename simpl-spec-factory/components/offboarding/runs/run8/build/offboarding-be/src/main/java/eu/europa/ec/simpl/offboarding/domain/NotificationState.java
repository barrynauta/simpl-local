package eu.europa.ec.simpl.offboarding.domain;

/** State of the e-mail notice of an attempt. */
public enum NotificationState {
    NOT_APPLICABLE,
    QUEUED,
    SENT,
    NO_ADDRESS
}
