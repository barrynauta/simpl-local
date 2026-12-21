package eu.simpl.contract.manager.domain;

/** Lifecycle actions of D7. */
public enum LifecycleAction {
    REQUEST_REVOCATION,
    ACCEPT_REVOCATION,
    REJECT_REVOCATION,
    SUSPEND,
    REQUEST_REACTIVATION,
    REACTIVATE,
    TERMINATE
}
