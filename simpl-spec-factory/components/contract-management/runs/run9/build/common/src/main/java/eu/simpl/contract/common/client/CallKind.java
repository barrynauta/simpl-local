package eu.simpl.contract.common.client;

/** Calls inside a request and background calls use separate circuit breakers (D64, API-X05). */
public enum CallKind {
    REQUEST,
    BACKGROUND
}
