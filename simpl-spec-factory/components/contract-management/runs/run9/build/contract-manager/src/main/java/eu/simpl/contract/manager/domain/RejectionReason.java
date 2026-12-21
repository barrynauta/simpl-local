package eu.simpl.contract.manager.domain;

/** Rejection reasons of D16, D17, D41 and D47. */
public enum RejectionReason {
    MISSING_CONTRACT_DATA,
    SCHEMA_OR_CONTENT_VALIDATION_FAILURE,
    PAYLOAD_INTEGRITY_MISMATCH,
    CONTRACT_VALIDITY_ISSUE,
    CONSUMER_CREDENTIAL_TRUST_ISSUE,
    PROVIDER_CREDENTIAL_TRUST_ISSUE,
    INVALID_CONSUMER_SIGNATURE,
    INVALID_PROVIDER_SIGNATURE,
    EXISTING_USAGE_CONTRACT,
    TECHNICAL_VALIDATION_ERROR,
    ESTABLISHMENT_TIMEOUT;

    /** The trust reason for a credential received on this side: the counter-party's credential. */
    public static RejectionReason trustIssue(Side side) {
        return side == Side.PROVIDER ? CONSUMER_CREDENTIAL_TRUST_ISSUE : PROVIDER_CREDENTIAL_TRUST_ISSUE;
    }

    public static RejectionReason invalidSignature(Side side) {
        return side == Side.PROVIDER ? INVALID_CONSUMER_SIGNATURE : INVALID_PROVIDER_SIGNATURE;
    }
}
