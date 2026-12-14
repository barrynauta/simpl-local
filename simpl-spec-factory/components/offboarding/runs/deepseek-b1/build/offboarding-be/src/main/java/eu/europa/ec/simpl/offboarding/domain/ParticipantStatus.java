package eu.europa.ec.simpl.offboarding.domain;

/**
 * Life-cycle status of a participant (AD-02). ACTIVE: may act. OFFBOARDING: no new credentials,
 * off-boarding running or interrupted, never final. OFFBOARDED: final, every credential revoked.
 */
public enum ParticipantStatus {
    ACTIVE,
    OFFBOARDING,
    OFFBOARDED
}
