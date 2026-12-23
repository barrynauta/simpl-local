package eu.europa.ec.simpl.domebridge.domain;

import java.util.Map;

/** A prepared change of the profile and what DOME answered to it (DOME-R16). A null value in the patch clears a field. */
public record ProfileChange(State state, Map<String, String> profile, String note) {

    /** State of a profile change. */
    public enum State {
        PENDING,
        CONFIRMED,
        REFUSED
    }

    boolean isPending() {
        return state == State.PENDING;
    }
}
