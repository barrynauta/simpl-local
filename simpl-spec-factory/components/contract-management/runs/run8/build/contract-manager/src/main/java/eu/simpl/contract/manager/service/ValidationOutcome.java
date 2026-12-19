package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.ValidationResult;

/**
 * The result of one validation run (D16).
 *
 * @param result SUCCESS, REJECTED or FAILED
 * @param reason rejection reason, null on SUCCESS
 * @param detail detail text, may be null
 */
public record ValidationOutcome(ValidationResult result, RejectionReason reason, String detail) {

    public static ValidationOutcome success() {
        return new ValidationOutcome(ValidationResult.SUCCESS, null, null);
    }

    public static ValidationOutcome rejected(RejectionReason reason) {
        return new ValidationOutcome(ValidationResult.REJECTED, reason, null);
    }

    public static ValidationOutcome failed(String detail) {
        return new ValidationOutcome(ValidationResult.FAILED, RejectionReason.TECHNICAL_VALIDATION_ERROR, detail);
    }
}
