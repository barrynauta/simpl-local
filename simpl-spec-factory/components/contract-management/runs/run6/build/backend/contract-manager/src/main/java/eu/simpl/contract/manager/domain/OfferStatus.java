package eu.simpl.contract.manager.domain;

/** Offer status in the Contract Manager (D5, D8); ACCEPTED is written APPROVED on the connector-facing enum. */
public enum OfferStatus {
    CREATED,
    ACCEPTED,
    REJECTED;

    public String wireValue() {
        return this == ACCEPTED ? "APPROVED" : name();
    }
}
