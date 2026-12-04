package eu.simpl.onboarding.service;

import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.Enums.ExecutionStatus;
import eu.simpl.onboarding.domain.Enums.RequestStatus;
import eu.simpl.onboarding.domain.Evaluation;
import eu.simpl.onboarding.domain.StateMachine;
import eu.simpl.onboarding.domain.StateMachine.Action;
import eu.simpl.onboarding.persistence.DocumentEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Body;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.ProblemType;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** Submit, revision, reject and re-running FAULT rules (D7, D8, D9, D15). Status changes keep the optimistic lock. */
@Service
public class LifecycleService {

    static final String MISSING_DOCUMENTS = "Missing mandatory documents";
    static final String NO_FAULT = "Validation rule executions in FAULT status not found";

    private final RequestService requestService;
    private final Repositories.Requests requests;
    private final Repositories.Documents documents;
    private final Repositories.Executions executions;
    private final EvaluationService evaluation;
    private final Transitions transitions;
    private final MailOutbox mail;
    private final Views views;
    private final OnboardingProperties props;

    public LifecycleService(RequestService requestService, Repositories.Requests requests,
                            Repositories.Documents documents, Repositories.Executions executions,
                            EvaluationService evaluation, Transitions transitions, MailOutbox mail, Views views,
                            OnboardingProperties props) {
        this.requestService = requestService;
        this.requests = requests;
        this.documents = documents;
        this.executions = executions;
        this.evaluation = evaluation;
        this.transitions = transitions;
        this.mail = mail;
        this.views = views;
        this.props = props;
    }

    @Transactional
    public RequestDto submit(String id, Caller caller) {
        RequestEntity r = requestService.load(id, caller);
        RequestService.require(Action.SUBMIT, r);
        if (r.getSubmitCount() >= props.maxSubmissionsPerRequest()) {
            throw new ApiException(ProblemType.LIMIT_REACHED, "A request may be submitted at most "
                    + props.maxSubmissionsPerRequest() + " times");
        }
        List<DocumentEntity> docs = documents.findByRequestIdOrderByPositionAsc(r.getId());
        if (docs.stream().anyMatch(d -> d.getMandatory() && (d.getFilesize() == null || d.getFilesize() <= 0))) {
            throw ApiException.precondition(MISSING_DOCUMENTS);
        }
        List<RuleExecutionEntity> toRun = executions.findByRequestIdOrderByPositionAsc(r.getId()).stream()
                .filter(e -> Evaluation.mustRunOnSubmit(ExecutionStatus.valueOf(e.getStatus()))).toList();
        r.setSubmitCount(r.getSubmitCount() + 1);
        RequestStatus target = StateMachine.submitTarget(!toRun.isEmpty());
        transitions.move(r, target, caller.username());
        if (target == RequestStatus.EVALUATING) {
            evaluation.start(r, toRun);
        } else {
            mail.readyForReview(r);
        }
        requests.saveAndFlush(r);
        return views.request(r);
    }

    @Transactional
    public RequestDto requestRevision(String id, Caller caller) {
        RequestEntity r = requestService.load(id, caller);
        RequestService.require(Action.REQUEST_REVISION, r);
        transitions.move(r, StateMachine.target(Action.REQUEST_REVISION), caller.username());
        requests.saveAndFlush(r);
        mail.toApplicant(r, MailOutbox.ApplicantEvent.REVISION_REQUESTED);
        return views.request(r);
    }

    @Transactional
    public RequestDto reject(String id, JsonNode json, Caller caller) {
        UUID requestId = Body.parseUuid(id, "onboardingRequestId");
        Body body = Body.object(json).allow(Set.of("rejectionCause"), Set.of());
        String cause = body.plainText("rejectionCause", true, 1, 255);
        if (cause.isBlank()) {
            throw ApiException.invalid("Property 'rejectionCause' must not be blank");
        }
        RequestEntity r = requestService.load(requestId, caller);
        RequestService.require(Action.REJECT, r);
        r.setRejectionCause(cause);
        transitions.move(r, StateMachine.target(Action.REJECT), caller.username());
        requests.saveAndFlush(r);
        mail.toApplicant(r, MailOutbox.ApplicantEvent.REJECTED);
        return views.request(r);
    }

    @Transactional
    public void evaluateFaultRules(String id, Caller caller) {
        RequestEntity r = requestService.load(id, caller);
        RequestService.require(Action.EVALUATE_FAULT_RULES, r);
        List<RuleExecutionEntity> faults = executions.findByRequestIdOrderByPositionAsc(r.getId()).stream()
                .filter(e -> ExecutionStatus.FAULT.name().equals(e.getStatus())).toList();
        if (faults.isEmpty()) {
            throw ApiException.precondition(NO_FAULT);
        }
        transitions.move(r, StateMachine.target(Action.EVALUATE_FAULT_RULES), caller.username());
        evaluation.start(r, faults);
        requests.saveAndFlush(r);
    }
}
