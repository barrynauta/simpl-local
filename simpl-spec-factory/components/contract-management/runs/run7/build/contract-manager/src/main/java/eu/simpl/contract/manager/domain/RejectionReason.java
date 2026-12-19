package eu.simpl.contract.manager.domain;

import eu.simpl.contract.manager.domain.Enums.Side;

/** Rejection reasons of D16, D17, D41 and D47. The side-specific names follow the side that validates. */
public final class RejectionReason {
    public static final String MISSING_CONTRACT_DATA = "MISSING_CONTRACT_DATA";
    public static final String SCHEMA = "SCHEMA_OR_CONTENT_VALIDATION_FAILURE";
    public static final String INTEGRITY = "PAYLOAD_INTEGRITY_MISMATCH";
    public static final String VALIDITY = "CONTRACT_VALIDITY_ISSUE";
    public static final String TECHNICAL = "TECHNICAL_VALIDATION_ERROR";
    public static final String EXISTING = "EXISTING_USAGE_CONTRACT";
    public static final String ESTABLISHMENT_TIMEOUT = "ESTABLISHMENT_TIMEOUT";

    private RejectionReason() {}

    /** The Provider validates the Consumer's credential, the Consumer the Provider's. */
    public static String trust(Side validatingSide) {
        return validatingSide == Side.PROVIDER ? "CONSUMER_CREDENTIAL_TRUST_ISSUE" : "PROVIDER_CREDENTIAL_TRUST_ISSUE";
    }

    public static String signature(Side validatingSide) {
        return validatingSide == Side.PROVIDER ? "INVALID_CONSUMER_SIGNATURE" : "INVALID_PROVIDER_SIGNATURE";
    }
}
