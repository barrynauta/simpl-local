package eu.simpl.onboarding.service;

import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.client.ExternalClients.IdpClient;
import eu.simpl.onboarding.client.ExternalClients.SapClient;
import eu.simpl.onboarding.domain.Enums.RequestStatus;
import eu.simpl.onboarding.domain.StateMachine.Action;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Body;
import eu.simpl.onboarding.web.Caller;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The approval saga of D17 and D70: create the participant in the Identity Provider (Idempotency-Key = request id),
 * assign the identity attributes in the Security Attributes Provider, then commit APPROVED. A failed step or a lost
 * race compensates the steps already done.
 */
@Service
public class ApprovalService {

    private static final Logger LOG = LoggerFactory.getLogger(ApprovalService.class);
    static final String NO_ATTRIBUTES = "At least one identity attribute is required for approval";

    private final RequestService requestService;
    private final Repositories.Requests requests;
    private final IdpClient idp;
    private final SapClient sap;
    private final Transitions transitions;
    private final MailOutbox mail;
    private final Views views;
    private final TransactionTemplate tx;

    public ApprovalService(RequestService requestService, Repositories.Requests requests, IdpClient idp,
                           SapClient sap, Transitions transitions, MailOutbox mail, Views views,
                           TransactionTemplate tx) {
        this.requestService = requestService;
        this.requests = requests;
        this.idp = idp;
        this.sap = sap;
        this.transitions = transitions;
        this.mail = mail;
        this.views = views;
        this.tx = tx;
    }

    /** What the saga needs, read in a short transaction. */
    record Snapshot(UUID id, long version, String organization, String contactEmail, String participantType,
                    List<String> codes) {
        static Snapshot of(RequestEntity r) {
            return new Snapshot(r.getId(), r.getVersion(), r.getOrganization(), r.getContactEmail(),
                    r.getParticipantType(), List.copyOf(r.getIdentityAttributes()));
        }
    }

    /** POST .../approve by the NOTARY. */
    public RequestDto approve(String id, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        Snapshot s = tx.execute(st -> {
            RequestEntity r = requestService.load(requestId, caller);
            RequestService.require(Action.APPROVE, r);
            if (r.getIdentityAttributes().isEmpty()) {
                throw ApiException.precondition(NO_ATTRIBUTES);
            }
            return Snapshot.of(r);
        });
        List<String> unknown = sap.unknownCodes(s.codes());
        if (!unknown.isEmpty()) {
            throw ApiException.precondition("Unknown identity attribute code: " + unknown.get(0));
        }
        UUID participantId = externalSteps(s);
        try {
            return tx.execute(st -> {
                RequestEntity r = requests.findById(requestId).orElseThrow(ApiException::notPermitted);
                if (r.getVersion() != s.version() || !RequestStatus.IN_REVIEW.name().equals(r.getStatus())) {
                    throw ApiException.notPermitted();
                }
                commit(r, participantId, caller.username());
                return views.request(r);
            });
        } catch (ApiException | OptimisticLockingFailureException e) {
            compensate(s, participantId);
            throw ApiException.notPermitted();
        }
    }

    /** D8 outcome (3): automatic approval at the end of an evaluation. A failure moves the request to IN_REVIEW. */
    public void autoApprove(UUID requestId) {
        Snapshot s = tx.execute(st -> requests.findById(requestId)
                .filter(r -> RequestStatus.EVALUATING.name().equals(r.getStatus()))
                .map(Snapshot::of).orElse(null));
        if (s == null) {
            return;
        }
        UUID participantId;
        try {
            if (s.codes().isEmpty() || !sap.unknownCodes(s.codes()).isEmpty()) {
                throw ApiException.precondition(NO_ATTRIBUTES);
            }
            participantId = externalSteps(s);
        } catch (RuntimeException e) {
            LOG.warn("automatic approval of {} failed: {}", requestId, e.getMessage());
            toReview(s);
            return;
        }
        try {
            tx.executeWithoutResult(st -> {
                RequestEntity r = requests.findById(requestId).orElseThrow(ApiException::notPermitted);
                if (r.getVersion() != s.version() || !RequestStatus.EVALUATING.name().equals(r.getStatus())) {
                    throw ApiException.notPermitted();
                }
                commit(r, participantId, null);
            });
        } catch (ApiException | OptimisticLockingFailureException e) {
            compensate(s, participantId);
            toReview(s);
        }
    }

    private void toReview(Snapshot s) {
        try {
            tx.executeWithoutResult(st -> requests.findById(s.id())
                    .filter(r -> RequestStatus.EVALUATING.name().equals(r.getStatus()))
                    .ifPresent(r -> {
                        transitions.move(r, RequestStatus.IN_REVIEW, null);
                        requests.saveAndFlush(r);
                        mail.readyForReview(r);
                    }));
        } catch (OptimisticLockingFailureException e) {
            LOG.info("request {} changed during automatic approval; left as is", s.id());
        }
    }

    private void commit(RequestEntity r, UUID participantId, String actor) {
        transitions.move(r, RequestStatus.APPROVED, actor);
        r.setParticipantId(participantId);
        requests.saveAndFlush(r);
        mail.toApplicant(r, MailOutbox.ApplicantEvent.APPROVED);
    }

    /** Steps 2 and 3 of D17. Step 3 failing compensates step 2. */
    private UUID externalSteps(Snapshot s) {
        UUID participantId = idp.createParticipant(s.id(), s.organization(), s.contactEmail(), s.participantType());
        try {
            sap.assign(participantId, s.codes());
        } catch (RuntimeException e) {
            deleteParticipant(s.id(), participantId);
            throw e;
        }
        return participantId;
    }

    /** D70: delete the participant and reset its identity attributes. */
    private void compensate(Snapshot s, UUID participantId) {
        try {
            sap.assign(participantId, List.of());
        } catch (RuntimeException e) {
            LOG.error("compensation: identity attribute reset failed for request {} participant {}", s.id(),
                    participantId);
        }
        deleteParticipant(s.id(), participantId);
    }

    private void deleteParticipant(UUID requestId, UUID participantId) {
        try {
            idp.deleteParticipant(participantId);
        } catch (RuntimeException e) {
            LOG.error("compensation: participant deletion failed for request {} participant {}", requestId,
                    participantId);
        }
    }
}
