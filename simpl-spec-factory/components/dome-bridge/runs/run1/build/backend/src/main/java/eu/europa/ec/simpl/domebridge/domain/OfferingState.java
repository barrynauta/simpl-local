package eu.europa.ec.simpl.domebridge.domain;

/** States of an offering record (section 3.3). */
public enum OfferingState {
    PUBLISHING,
    PUBLISHED,
    ALIGNING,
    FAILED,
    WITHDRAWING,
    WITHDRAWN;

    /** True while a work item changes the DOME offering. */
    public boolean isInWork() {
        return this == PUBLISHING || this == ALIGNING || this == WITHDRAWING;
    }
}
