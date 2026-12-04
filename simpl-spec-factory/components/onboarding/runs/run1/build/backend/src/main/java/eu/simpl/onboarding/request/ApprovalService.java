package eu.simpl.onboarding.request;

import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.Messages;
import eu.simpl.onboarding.domain.OnboardingStatus;
import eu.simpl.onboarding.domain.RequestStateMachine.Transition;
import eu.simpl.onboarding.integration.IdentityProviderClient;
import eu.simpl.onboarding.integration.SecurityAttributesClient;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RequestRepository;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Approval across systems as a saga with compensation (decision D17, rule MSV-08): (1) check the status and that the
 * request has identity attributes, (2) create the participant in the Identity Provider with the request id as
 * reference, (3) assign the identity attributes in the Security Attributes Provider, (4) set APPROVED. If step 3
 * fails the participant is deleted again; the request never shows an approval that did not happen.
 */
@Service
public class ApprovalService {

    private static final Logger LOG = LoggerFactory.getLogger(ApprovalService.class);

    private final RequestRepository requests;
    private final RequestAccess access;
    private final IdentityProviderClient identityProvider;
    private final SecurityAttributesClient securityAttributes;
    private final StatusChanger statusChanger;
    private final TransactionTemplate tx;

    public ApprovalService(
            RequestRepository requests,
            RequestAccess access,
            IdentityProviderClient identityProvider,
            SecurityAttributesClient securityAttributes,
            StatusChanger statusChanger,
            TransactionTemplate tx) {
        this.requests = requests;
        this.access = access;
        this.identityProvider = identityProvider;
        this.securityAttributes = securityAttributes;
        this.statusChanger = statusChanger;
        this.tx = tx;
    }

    /** What the saga needs, read in the first transaction. */
    record Snapshot(
            UUID id,
            long version,
            String organization,
            String contactEmail,
            String participantType,
            List<String> codes) {}

    /**
     * Manual approval by the NOTARY.
     *
     * @param id the request id
     * @param actor the NOTARY
     * @throws ApiException 404, 409, 400 preconditionNotMet, 503 or 504
     */
    public void approve(UUID id, BusinessLog.Actor actor) {
        Snapshot snapshot = tx.execute(status -> {
            RequestEntity r = access.loadAny(id);
            statusChanger.check(r, Transition.APPROVE);
            return snapshot(r);
        });
        UUID participantId = provision(snapshot);
        tx.executeWithoutResult(status -> {
            RequestEntity r = access.loadAny(id);
            if (r.getVersion() != snapshot.version() || r.getStatus() != OnboardingStatus.IN_REVIEW) {
                throw ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED);
            }
            r.setParticipantId(participantId);
            statusChanger.apply(r, Transition.APPROVE, actor);
        });
    }

    /**
     * Automatic approval at the end of an evaluation. On any failure the request goes to IN_REVIEW instead.
     *
     * @param id the request id (EVALUATING)
     */
    public void approveAutomatically(UUID id) {
        Snapshot snapshot = tx.execute(status -> requests.findById(id)
                .filter(r -> r.getStatus() == OnboardingStatus.EVALUATING)
                .map(this::snapshot)
                .orElse(null));
        if (snapshot == null) {
            return;
        }
        UUID participantId;
        try {
            participantId = provision(snapshot);
        } catch (ApiException e) {
            LOG.warn("Automatic approval failed, the request goes to review: {}", e.getMessage());
            finishEvaluation(id, snapshot.version(), Transition.EVALUATION_TO_REVIEW, null);
            return;
        }
        finishEvaluation(id, snapshot.version(), Transition.EVALUATION_APPROVED, participantId);
    }

    private void finishEvaluation(UUID id, long version, Transition transition, UUID participantId) {
        tx.executeWithoutResult(status -> requests.findById(id)
                .filter(r -> r.getStatus() == OnboardingStatus.EVALUATING && r.getVersion() == version)
                .ifPresent(r -> {
                    if (participantId != null) {
                        r.setParticipantId(participantId);
                    }
                    statusChanger.apply(r, transition, BusinessLog.Actor.system());
                }));
    }

    private Snapshot snapshot(RequestEntity r) {
        if (r.getIdentityAttributes().isEmpty()) {
            throw ApiException.precondition(Messages.NO_IDENTITY_ATTRIBUTES);
        }
        return new Snapshot(
                r.getId(),
                r.getVersion(),
                r.getOrganization(),
                r.getContactEmail(),
                r.getParticipantType().name(),
                List.copyOf(r.getIdentityAttributes()));
    }

    private UUID provision(Snapshot s) {
        UUID participantId =
                identityProvider.createParticipant(s.id(), s.organization(), s.contactEmail(), s.participantType());
        try {
            securityAttributes.assign(participantId, s.codes());
        } catch (ApiException e) {
            compensate(s.id(), participantId);
            throw e;
        }
        return participantId;
    }

    private void compensate(UUID requestId, UUID participantId) {
        try {
            identityProvider.deleteParticipant(participantId);
        } catch (ApiException e) {
            LOG.atError()
                    .addKeyValue("onboardingRequestId", requestId)
                    .addKeyValue("participantId", participantId)
                    .setMessage("Compensation failed: the participant could not be deleted")
                    .log();
        }
    }
}
