package eu.europa.ec.simpl.onboarding.notification;

import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import java.time.Instant;
import java.util.UUID;

/**
 * An e-mail to send after the status change is committed (D20 as amended). Carries a copy of the data, so the mail can
 * be built even when the request is deleted later.
 */
public record MailEvent(
        Kind kind,
        UUID requestId,
        String organization,
        String applicantFirstName,
        String applicantEmail,
        Instant creationTimestamp,
        RequestStatus status,
        String rejectionCause) {

    public enum Kind {
        /** Applicant: the request moved to a new status (SIMPL-19833 AC1 to AC5). */
        APPLICANT_STATUS,
        /** Applicant: the request expired (SIMPL-19833 AC6, D12). */
        APPLICANT_EXPIRED,
        /** Every NOTARY: the request is ready for review (D20). */
        NOTARY_REVIEW,
        /** Every NOTARY: the request was approved automatically (D20). */
        NOTARY_AUTO_APPROVED
    }

    public static MailEvent of(Kind kind, OnboardingRequestEntity r) {
        return new MailEvent(
                kind,
                r.getId(),
                r.getOrganization(),
                r.getApplicantFirstName(),
                r.getApplicantEmail(),
                r.getCreationTimestamp(),
                r.getStatus(),
                r.getRejectionCause());
    }
}
