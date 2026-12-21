package eu.simpl.contract.common;

/** Who may call an operation (D26, D50). */
public enum Access {
    /** No credentials (health, D52). */
    PUBLIC,
    /** User token with CONTRACT_READ or CONTRACT_WRITE. */
    READ,
    /** User token with CONTRACT_WRITE. */
    WRITE,
    /** One of the API keys named in the route. */
    KEY
}
