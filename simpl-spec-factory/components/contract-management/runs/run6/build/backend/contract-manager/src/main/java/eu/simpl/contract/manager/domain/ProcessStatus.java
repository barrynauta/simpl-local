package eu.simpl.contract.manager.domain;

/** Open request or decision on the usage contract, seen from this side (D5, D7). */
public enum ProcessStatus {
    NONE,
    ACCEPTED,
    REVOCATION_REQUESTED,
    REVOCATION_PENDING,
    REACTIVATION_REQUESTED,
    REACTIVATION_PENDING
}
