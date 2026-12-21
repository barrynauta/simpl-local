package eu.simpl.contract.manager.domain;

/** Work done after a commit (D13, D16, D20, D41). */
public enum TaskType {
    VALIDATION,
    PROVIDER_SIGNING,
    NOTIFICATION,
    EMAIL
}
