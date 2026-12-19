package eu.simpl.contract.manager.domain;

/** Process status (D5, D7). */
public enum ProcessStatus {
    NONE,
    ACCEPTED,
    REVOCATION_REQUESTED,
    REVOCATION_PENDING,
    REACTIVATION_REQUESTED,
    REACTIVATION_PENDING
}
