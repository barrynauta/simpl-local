package eu.simpl.contract.manager.domain;

/** Actions a user may take now (D21). */
public enum AvailableAction {
    ACCEPT_OFFER,
    REJECT_OFFER,
    REQUEST_REVOCATION,
    ACCEPT_REVOCATION,
    REJECT_REVOCATION,
    SUSPEND,
    REQUEST_REACTIVATION,
    REACTIVATE,
    TERMINATE,
    UPDATE_CONSENT
}
