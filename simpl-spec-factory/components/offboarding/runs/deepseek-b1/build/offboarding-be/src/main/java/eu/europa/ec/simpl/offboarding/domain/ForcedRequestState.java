package eu.europa.ec.simpl.offboarding.domain;

/**
 * The state of a forced off-boarding request (AD-20). EXPIRED is derived on read and written by the
 * expiry job (D146).
 */
public enum ForcedRequestState {
    PENDING,
    CONFIRMED,
    CANCELLED,
    EXPIRED
}
