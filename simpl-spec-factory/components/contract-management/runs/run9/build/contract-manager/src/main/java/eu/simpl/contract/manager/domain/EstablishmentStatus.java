package eu.simpl.contract.manager.domain;

/** Establishment status (D5, D6). FINALIZED and TERMINATED are final. */
public enum EstablishmentStatus {
    INITIATED,
    CREATED,
    FINALIZING,
    FINALIZED,
    TERMINATED
}
