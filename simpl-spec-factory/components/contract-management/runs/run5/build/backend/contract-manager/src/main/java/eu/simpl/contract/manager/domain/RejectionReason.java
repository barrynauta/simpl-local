package eu.simpl.contract.manager.domain;

/** Rejection reasons of D16, D17, D41 and D47. */
public enum RejectionReason {
    MISSING_CONTRACT_DATA("Stored contract data needed for the comparison is missing"),
    SCHEMA_OR_CONTENT_VALIDATION_FAILURE("The credential subject lacks a field or has a wrong type"),
    PAYLOAD_INTEGRITY_MISMATCH("The credential subject differs from the stored usage contract"),
    CONTRACT_VALIDITY_ISSUE("The credential is expired or not yet valid"),
    CONSUMER_CREDENTIAL_TRUST_ISSUE(RejectionReason.TRUST),
    PROVIDER_CREDENTIAL_TRUST_ISSUE(RejectionReason.TRUST),
    INVALID_CONSUMER_SIGNATURE(RejectionReason.SIGNATURE),
    INVALID_PROVIDER_SIGNATURE(RejectionReason.SIGNATURE),
    EXISTING_USAGE_CONTRACT("Another usage contract for this Consumer and resource exists"),
    TECHNICAL_VALIDATION_ERROR("A technical error stopped the validation"),
    ESTABLISHMENT_TIMEOUT("The establishment did not progress within the establishment timeout");

    private static final String TRUST = "The credential issuer is not trusted or the credential is not active";
    private static final String SIGNATURE = "The credential signature is not valid";

    private final String detail;

    RejectionReason(String detail) {
        this.detail = detail;
    }

    /** The side-specific trust reason: CONSUMER_ names on the Provider side, PROVIDER_ names on the Consumer side. */
    public static RejectionReason trustIssue(Side side) {
        return side == Side.PROVIDER ? CONSUMER_CREDENTIAL_TRUST_ISSUE : PROVIDER_CREDENTIAL_TRUST_ISSUE;
    }

    public static RejectionReason invalidSignature(Side side) {
        return side == Side.PROVIDER ? INVALID_CONSUMER_SIGNATURE : INVALID_PROVIDER_SIGNATURE;
    }

    /** The validation detail written with a REJECTED result. */
    public String detail() {
        return detail;
    }
}
