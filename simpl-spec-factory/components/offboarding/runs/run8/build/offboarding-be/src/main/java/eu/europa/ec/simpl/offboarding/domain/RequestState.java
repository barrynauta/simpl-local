package eu.europa.ec.simpl.offboarding.domain;

/** State of a forced off-boarding request. */
public enum RequestState {
    PENDING,
    CONFIRMED,
    CANCELLED,
    EXPIRED
}
