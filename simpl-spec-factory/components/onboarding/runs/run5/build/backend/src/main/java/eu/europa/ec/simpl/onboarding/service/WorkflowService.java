package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.logging.BusinessLog;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestRepository;
import eu.europa.ec.simpl.onboarding.persistence.RequestDocumentEntity;
import eu.europa.ec.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.europa.ec.simpl.onboarding.persistence.RuleSnapshotEntity;
import eu.europa.ec.simpl.onboarding.web.ApiException;
import eu.europa.ec.simpl.onboarding.web.Caller;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The user-triggered status moves (D7 as amended: illegal moves answer 400 'Operation not permitted'; D8; D9; D17). */
@Service
public class WorkflowService {

    public static final String MISSING_DOCUMENTS = "Missing mandatory documents";
    public static final String NO_FAULTS = "Validation rule executions in FAULT status not found";

    private static final Set<ExecutionStatus> TO_RUN_ON_SUBMIT =
            EnumSet.of(ExecutionStatus.NOT_EXECUTED, ExecutionStatus.FAULT, ExecutionStatus.IN_PROGRESS);

    private final OnboardingRequestRepository requests;
    private final RequestService requestService;
    private final ApprovalService approval;
    private final Transitions transitions;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public WorkflowService(
            OnboardingRequestRepository requests,
            RequestService requestService,
            ApprovalService approval,
            Transitions transitions,
            ApplicationEventPublisher events,
            Clock clock) {
        this.requests = requests;
        this.requestService = requestService;
        this.approval = approval;
        this.transitions = transitions;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public OnboardingRequestEntity submit(UUID id, Caller caller) {
        OnboardingRequestEntity r = requestService.access(id, caller);
        if (r.getStatus() != RequestStatus.IN_PROGRESS) {
            throw ApiException.transitionForbidden();
        }
        for (RequestDocumentEntity d : r.getDocuments()) {
            if (d.isMandatory() && !d.hasContent()) {
                throw ApiException.badRequest(MISSING_DOCUMENTS);
            }
        }
        Instant now = clock.instant();
        boolean anyToRun = false;
        for (RuleSnapshotEntity s : r.getRuleSnapshots()) {
            RuleExecutionEntity e = s.getExecution();
            if (e != null && TO_RUN_ON_SUBMIT.contains(e.getStatus())) {
                e.start(now);
                anyToRun = true;
            }
        }
        BusinessLog.Actor actor = new BusinessLog.Actor(caller.subject());
        if (anyToRun) {
            transitions.move(r, RequestStatus.EVALUATING, actor);
            events.publishEvent(new EvaluationRequested(r.getId()));
        } else {
            transitions.move(r, RequestStatus.IN_REVIEW, actor);
        }
        requests.flush();
        return RequestService.initialise(r);
    }

    @Transactional
    public OnboardingRequestEntity requestRevision(UUID id, Caller caller) {
        OnboardingRequestEntity r = requestService.access(id, caller);
        if (r.getStatus() != RequestStatus.IN_REVIEW) {
            throw ApiException.transitionForbidden();
        }
        transitions.move(r, RequestStatus.IN_PROGRESS, new BusinessLog.Actor(caller.subject()));
        requests.flush();
        return RequestService.initialise(r);
    }

    @Transactional
    public OnboardingRequestEntity reject(UUID id, Caller caller, Dtos.RejectInput body) {
        if (body == null
                || body.rejectionCause() == null
                || body.rejectionCause().isBlank()) {
            throw ApiException.badRequest("rejectionCause is required");
        }
        if (body.rejectionCause().length() > 255) {
            throw ApiException.badRequest("rejectionCause must be at most 255 characters");
        }
        OnboardingRequestEntity r = requestService.access(id, caller);
        if (r.getStatus() != RequestStatus.IN_REVIEW) {
            throw ApiException.transitionForbidden();
        }
        r.setRejectionCause(body.rejectionCause());
        transitions.move(r, RequestStatus.REJECTED, new BusinessLog.Actor(caller.subject()));
        requests.flush();
        return RequestService.initialise(r);
    }

    @Transactional
    public OnboardingRequestEntity approve(UUID id, Caller caller) {
        OnboardingRequestEntity r = requestService.access(id, caller);
        if (r.getStatus() != RequestStatus.IN_REVIEW) {
            throw ApiException.transitionForbidden();
        }
        UUID participantId = approval.createParticipant(r, caller.bearerToken());
        r.setParticipantId(participantId);
        transitions.move(r, RequestStatus.APPROVED, new BusinessLog.Actor(caller.subject()));
        requests.flush();
        return RequestService.initialise(r);
    }

    @Transactional
    public void evaluateFaultRules(UUID id, Caller caller) {
        OnboardingRequestEntity r = requestService.access(id, caller);
        if (r.getStatus() != RequestStatus.IN_REVIEW) {
            throw ApiException.transitionForbidden();
        }
        List<RuleExecutionEntity> faults = r.getRuleSnapshots().stream()
                .map(RuleSnapshotEntity::getExecution)
                .filter(e -> e != null && e.getStatus() == ExecutionStatus.FAULT)
                .toList();
        if (faults.isEmpty()) {
            throw ApiException.badRequest(NO_FAULTS);
        }
        Instant now = clock.instant();
        faults.forEach(e -> e.start(now));
        transitions.move(r, RequestStatus.EVALUATING, new BusinessLog.Actor(caller.subject()));
        events.publishEvent(new EvaluationRequested(r.getId()));
        requests.flush();
    }
}
