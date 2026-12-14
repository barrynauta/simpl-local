package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.onboarding.client.SecurityAttributesClient;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * The cross-system approval steps (D17 as settled): create the participant in the Identity Provider, then assign the
 * identity attributes in the Security Attributes Provider (skipped for an empty list). The caller sets APPROVED in the
 * same transaction; a failure leaves the request as it was.
 */
@Component
public class ApprovalService {

    private final IdentityProviderClient idp;
    private final SecurityAttributesClient sap;

    public ApprovalService(IdentityProviderClient idp, SecurityAttributesClient sap) {
        this.idp = idp;
        this.sap = sap;
    }

    public UUID createParticipant(OnboardingRequestEntity r, String callerToken) {
        UUID participantId = idp.createParticipant(
                r.getOrganization(), r.getApplicantEmail(), r.getApplicantId(), r.getContactEmail(), callerToken);
        List<String> codes = List.copyOf(r.getIdentityAttributes());
        if (!codes.isEmpty()) {
            sap.assign(participantId, codes, callerToken);
        }
        return participantId;
    }
}
