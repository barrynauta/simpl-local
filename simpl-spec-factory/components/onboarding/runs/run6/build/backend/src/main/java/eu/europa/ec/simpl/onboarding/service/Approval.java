package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.onboarding.client.SecurityAttributesClient;
import eu.europa.ec.simpl.onboarding.domain.RequestEntity;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * The cross-system steps of an approval (D17 as settled): create the participant in the Identity Provider, then assign
 * the identity attributes in the Security Attributes Provider (skipped for an empty list). Runs inside the caller's
 * transaction, without compensation, as upstream. Deliberately not transactional itself: a dependency failure must not
 * mark the surrounding transaction rollback-only, so the automatic case can fall back to IN_REVIEW.
 */
@Component
public class Approval {

    private final IdentityProviderClient idp;
    private final SecurityAttributesClient sap;
    private final ParticipantTypes participantTypes;

    public Approval(IdentityProviderClient idp, SecurityAttributesClient sap, ParticipantTypes participantTypes) {
        this.idp = idp;
        this.sap = sap;
        this.participantTypes = participantTypes;
    }

    /** Runs the steps and sets participantId; throws DependencyException when a step fails. */
    public void provision(RequestEntity r) {
        UUID participantId = idp.createParticipant(
                r.organization,
                r.contactEmail,
                r.applicantSub,
                r.applicantEmail,
                participantTypes.value(r.participantTypeId));
        if (!r.identityAttributes.isEmpty()) {
            sap.assign(participantId, r.identityAttributes);
        }
        r.participantId = participantId;
    }
}
