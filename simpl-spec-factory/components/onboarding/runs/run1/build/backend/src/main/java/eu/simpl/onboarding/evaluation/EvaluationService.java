package eu.simpl.onboarding.evaluation;

import eu.simpl.onboarding.domain.EvaluationOutcome;
import eu.simpl.onboarding.domain.OnboardingStatus;
import eu.simpl.onboarding.domain.RequestStateMachine.Transition;
import eu.simpl.onboarding.domain.RuleDefinition;
import eu.simpl.onboarding.domain.RuleExecutionStatus;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.persistence.DocumentContentEntity;
import eu.simpl.onboarding.persistence.DocumentContentRepository;
import eu.simpl.onboarding.persistence.DocumentEntity;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RequestRepository;
import eu.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.simpl.onboarding.request.ApprovalService;
import eu.simpl.onboarding.request.RequestMapper;
import eu.simpl.onboarding.request.StatusChanger;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Runs the rule executions of an EVALUATING request on the bounded evaluation pool and decides the outcome (decision
 * D8). Executions to run are marked IN_PROGRESS by submit or retry; this service runs every IN_PROGRESS execution.
 * Results that arrive after the request left EVALUATING (deleted, or moved by the stuck job) are discarded.
 */
@Service
public class EvaluationService {

    private static final Logger LOG = LoggerFactory.getLogger(EvaluationService.class);

    private final RequestRepository requests;
    private final DocumentContentRepository contents;
    private final RuleEngine engine;
    private final StatusChanger statusChanger;
    private final ApprovalService approvals;
    private final RequestMapper mapper;
    private final JsonMapper json;
    private final TransactionTemplate tx;
    private final Executor executor;
    private final Clock clock;

    public EvaluationService(
            RequestRepository requests,
            DocumentContentRepository contents,
            RuleEngine engine,
            StatusChanger statusChanger,
            ApprovalService approvals,
            RequestMapper mapper,
            JsonMapper json,
            TransactionTemplate tx,
            @Qualifier("evaluationExecutor") Executor executor,
            Clock clock) {
        this.requests = requests;
        this.contents = contents;
        this.engine = engine;
        this.statusChanger = statusChanger;
        this.approvals = approvals;
        this.mapper = mapper;
        this.json = json;
        this.tx = tx;
        this.executor = executor;
        this.clock = clock;
    }

    /**
     * Starts the evaluation of a request after the current transaction commits.
     *
     * @param requestId the request, EVALUATING with IN_PROGRESS executions
     */
    public void startAfterCommit(UUID requestId) {
        Runnable start = () -> {
            try {
                executor.execute(() -> run(requestId));
            } catch (RejectedExecutionException e) {
                LOG.warn("Evaluation queue full; the stuck evaluation job will recover request {}", requestId);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    start.run();
                }
            });
        } else {
            start.run();
        }
    }

    /** One execution to run, with the documents it may read. */
    record Work(UUID executionId, RuleDefinition rule) {}

    record Plan(List<Work> work, Map<UUID, RuleEngine.DocumentView> documents) {}

    void run(UUID requestId) {
        try {
            Plan plan = tx.execute(status -> plan(requestId));
            if (plan == null) {
                return;
            }
            Map<UUID, RuleEngine.Outcome> outcomes = new HashMap<>();
            for (Work work : plan.work()) {
                outcomes.put(work.executionId(), engine.evaluate(work.rule(), plan.documents()));
            }
            EvaluationOutcome outcome = tx.execute(status -> record(requestId, outcomes));
            if (outcome == EvaluationOutcome.AUTO_APPROVE) {
                approvals.approveAutomatically(requestId);
            }
        } catch (RuntimeException e) {
            LOG.error("Evaluation of request {} failed; the stuck evaluation job will recover it", requestId, e);
        }
    }

    private Plan plan(UUID requestId) {
        RequestEntity request = requests.findById(requestId).orElse(null);
        if (request == null || request.getStatus() != OnboardingStatus.EVALUATING) {
            return null;
        }
        List<Work> work = new ArrayList<>();
        for (RuleExecutionEntity e : request.getExecutions()) {
            if (e.getStatus() == RuleExecutionStatus.IN_PROGRESS) {
                work.add(new Work(e.getId(), json.readValue(e.getDefinition(), RuleDefinition.class)));
            }
        }
        Map<UUID, RuleEngine.DocumentView> documents = new HashMap<>();
        for (DocumentEntity d : request.getDocuments()) {
            if (d.getDocumentTemplateId() == null) {
                continue;
            }
            byte[] content = d.hasContent()
                    ? contents.findById(d.getId())
                            .map(DocumentContentEntity::getContent)
                            .orElse(null)
                    : null;
            documents.put(
                    d.getDocumentTemplateId(),
                    new RuleEngine.DocumentView(
                            d.getId(),
                            d.getDocumentTemplateId(),
                            d.getType(),
                            d.getFilename(),
                            d.getMimeTypeValue(),
                            content));
        }
        return new Plan(work, documents);
    }

    private EvaluationOutcome record(UUID requestId, Map<UUID, RuleEngine.Outcome> outcomes) {
        RequestEntity request = requests.findById(requestId).orElse(null);
        if (request == null || request.getStatus() != OnboardingStatus.EVALUATING) {
            return null;
        }
        for (RuleExecutionEntity e : request.getExecutions()) {
            RuleEngine.Outcome outcome = outcomes.get(e.getId());
            if (outcome != null && e.getStatus() == RuleExecutionStatus.IN_PROGRESS) {
                e.finish(outcome.status(), mapper.remarksJson(outcome.remarks()), clock.instant());
            }
        }
        return conclude(request);
    }

    /**
     * Decides and applies the outcome once every execution has ended (also used by the stuck evaluation job).
     *
     * @param request the EVALUATING request, in a transaction
     * @return the outcome; AUTO_APPROVE is left to the caller (it needs dependency calls outside the transaction)
     */
    public EvaluationOutcome conclude(RequestEntity request) {
        boolean allEnded =
                request.getExecutions().stream().allMatch(e -> e.getStatus().isEnded());
        if (!allEnded) {
            return null;
        }
        List<EvaluationOutcome.ExecutionResult> results = request.getExecutions().stream()
                .map(e -> new EvaluationOutcome.ExecutionResult(e.getStatus(), e.isRequired(), e.isForApproval()))
                .toList();
        EvaluationOutcome outcome = EvaluationOutcome.decide(
                results, !request.getIdentityAttributes().isEmpty());
        switch (outcome) {
            case RETURN_FOR_CORRECTION ->
                statusChanger.apply(request, Transition.EVALUATION_RETURNED_FOR_CORRECTION, BusinessLog.Actor.system());
            case REVIEW -> statusChanger.apply(request, Transition.EVALUATION_TO_REVIEW, BusinessLog.Actor.system());
            case AUTO_APPROVE -> {
                // approval runs outside this transaction
            }
        }
        return outcome;
    }
}
