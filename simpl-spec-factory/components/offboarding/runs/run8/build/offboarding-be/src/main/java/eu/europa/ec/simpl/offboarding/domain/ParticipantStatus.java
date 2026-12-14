package eu.europa.ec.simpl.offboarding.domain;

/** Life-cycle status of a participant, kept by the Identity Provider (AD-02). */
public enum ParticipantStatus {
    ACTIVE,
    OFFBOARDING,
    OFFBOARDED;

    /** Position in the life cycle; a later status never goes back. */
    public boolean isAfter(ParticipantStatus other) {
        return ordinal() > other.ordinal();
    }
}
