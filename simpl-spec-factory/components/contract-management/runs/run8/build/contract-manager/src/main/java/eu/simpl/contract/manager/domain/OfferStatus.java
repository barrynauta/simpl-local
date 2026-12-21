package eu.simpl.contract.manager.domain;

/** Offer status in the Contract Manager (D5, D8); ACCEPTED is APPROVED on the connector-facing wire. */
public enum OfferStatus {
    CREATED,
    ACCEPTED,
    REJECTED
}
