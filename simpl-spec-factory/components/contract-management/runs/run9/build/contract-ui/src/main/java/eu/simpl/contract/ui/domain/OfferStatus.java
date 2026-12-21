package eu.simpl.contract.ui.domain;

/** Offer status of the UI backend copy (D5, D15): TERMINATED means timed out. */
public enum OfferStatus {
    CREATED,
    ACCEPTED,
    REJECTED,
    TERMINATED
}
