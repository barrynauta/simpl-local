package eu.simpl.contract.common.security;

/** How an operation authenticates its caller (D26). */
public enum Auth {
    PUBLIC,
    API_KEY,
    BEARER
}
