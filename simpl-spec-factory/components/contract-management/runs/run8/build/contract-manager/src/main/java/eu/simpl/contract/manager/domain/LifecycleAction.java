package eu.simpl.contract.manager.domain;

/** Lifecycle actions (D7, D22). */
public enum LifecycleAction {
    REQUEST_REVOCATION,
    ACCEPT_REVOCATION,
    REJECT_REVOCATION,
    SUSPEND,
    REQUEST_REACTIVATION,
    REACTIVATE,
    TERMINATE
}
