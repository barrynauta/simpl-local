package eu.simpl.contract.manager.domain;

/** Offer status in the Contract Manager (D5, D8). On the connector-facing wire ACCEPTED is written APPROVED. */
public enum OfferStatus {
    CREATED,
    ACCEPTED,
    REJECTED;

    public String wireValue() {
        return this == ACCEPTED ? "APPROVED" : name();
    }
}
