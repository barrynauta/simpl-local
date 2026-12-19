package eu.simpl.contract.manager.store;

/** Kinds of background work. */
public enum TaskKind {
    /** A connector notification (D13). */
    NOTIFY,
    /** An asynchronous validation (D16). */
    VALIDATE,
    /** A retry of the automatic Provider signing (D41). */
    PROVIDER_SIGNING,
    /** The email notification of D20. */
    EMAIL
}
