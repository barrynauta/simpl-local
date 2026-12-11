package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RemarkDto;
import eu.europa.ec.simpl.onboarding.client.DependencyException;
import eu.europa.ec.simpl.onboarding.domain.DocumentType;
import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import eu.europa.ec.simpl.onboarding.domain.RequestDocumentEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestRuleEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.repo.DocumentContentStore;
import eu.europa.ec.simpl.onboarding.repo.RequestRepository;
import eu.europa.ec.simpl.onboarding.service.BusinessLog.Actor;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Rule evaluation (D8): start marks the executions IN_PROGRESS and moves the request to EVALUATING in the caller's
 * transaction; after commit a worker runs the rules (dependency calls outside any transaction), stores each result,
 * and settles the outcome in one short transaction.
 */
@Service
public class EvaluationService {

    private static final Logger LOG = LoggerFactory.getLogger(EvaluationService.class);

    private final RequestRepository requests;
    private final DocumentContentStore contents;
    private final RuleEvaluator evaluator;
    private final Lifecycle lifecycle;
    private final Approval approval;
    private final Mapper mapper;
    private final EidasDocuments eidasDocuments;
    private final TransactionTemplate tx;
    private final Executor executor;

    public EvaluationService(
            RequestRepository requests,
            DocumentContentStore contents,
            RuleEvaluator evaluator,
            Lifecycle lifecycle,
            Approval approval,
            Mapper mapper,
            EidasDocuments eidasDocuments,
            PlatformTransactionManager txManager,
            @Qualifier("evaluationExecutor") Executor executor) {
        this.requests = requests;
        this.contents = contents;
        this.evaluator = evaluator;
        this.lifecycle = lifecycle;
        this.approval = approval;
        this.mapper = mapper;
        this.eidasDocuments = eidasDocuments;
        this.tx = new TransactionTemplate(txManager);
        this.executor = executor;
    }

    /**
     * Starts the given executions; must run inside a transaction. When nothing needs to run the request goes straight
     * to IN_REVIEW (D8).
     */
    public void start(RequestEntity r, List<RequestRuleEntity> toRun, Actor actor) {
        if (toRun.isEmpty()) {
            lifecycle.move(r, RequestStatus.IN_REVIEW, actor);
            return;
        }
        var now = lifecycle.now();
        for (RequestRuleEntity rule : toRun) {
            rule.status = ExecutionStatus.IN_PROGRESS;
            rule.executionStart = now;
            rule.executionEnd = null;
            rule.remarks = null;
        }
        lifecycle.move(r, RequestStatus.EVALUATING, actor);
        UUID requestId = r.id;
        List<UUID> ruleIds = toRun.stream().map(x -> x.id).toList();
        Runnable launch = () -> executor.execute(() -> run(requestId, ruleIds));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    launch.run();
                }
            });
        } else {
            launch.run();
        }
    }

    /** Snapshot of what one rule needs, read in a short transaction. */
    record Work(RequestRuleEntity rule, Map<UUID, RuleEvaluator.Doc> docs, String signature) {}

    void run(UUID requestId, List<UUID> ruleIds) {
        try {
            for (UUID ruleId : ruleIds) {
                Work w = tx.execute(s -> prepare(requestId, ruleId));
                if (w == null) {
                    return;
                }
                if (w.rule() == null) {
                    continue;
                }
                RuleEvaluator.Outcome outcome;
                try {
                    outcome = evaluator.evaluate(w.rule(), w.docs());
                } catch (RuntimeException e) {
                    LOG.warn(
                            "Rule {} of request {} failed: {}",
                            ruleId,
                            requestId,
                            e.getClass().getSimpleName());
                    outcome = new RuleEvaluator.Outcome(
                            ExecutionStatus.FAULT,
                            List.of(new RemarkDto("FAULT", "The rule could not be evaluated", w.rule().name)));
                }
                RuleEvaluator.Outcome o = outcome;
                retry(() -> tx.executeWithoutResult(s -> store(requestId, ruleId, o, w.signature())));
            }
            retry(() -> tx.executeWithoutResult(s -> settle(requestId)));
        } catch (RuntimeException e) {
            // The stuck-evaluation job recovers the request (D7, SIMPL-12206).
            LOG.error(
                    "Evaluation of request {} stopped: {}",
                    requestId,
                    e.getClass().getName());
        }
    }

    private static void retry(Runnable r) {
        for (int i = 0; ; i++) {
            try {
                r.run();
                return;
            } catch (OptimisticLockingFailureException e) {
                if (i >= 4) {
                    throw e;
                }
            }
        }
    }

    Work prepare(UUID requestId, UUID ruleId) {
        RequestEntity r = requests.findById(requestId).orElse(null);
        if (r == null || r.status != RequestStatus.EVALUATING) {
            return null;
        }
        RequestRuleEntity rule =
                r.rules.stream().filter(x -> x.id.equals(ruleId)).findFirst().orElse(null);
        if (rule == null || rule.status != ExecutionStatus.IN_PROGRESS) {
            return SKIP;
        }
        Set<UUID> docIds = Mapper.documentsOf(rule);
        Map<UUID, RuleEvaluator.Doc> docs = new HashMap<>();
        for (UUID id : docIds) {
            RequestDocumentEntity d = r.document(id);
            if (d == null) {
                continue;
            }
            byte[] content = d.hasContent() ? contents.read(id) : null;
            Map<UUID, String> eidas =
                    d.type == DocumentType.EIDAS && content != null ? eidasDocuments.valuesById(content) : null;
            String name = d.templateName != null ? d.templateName : d.description;
            docs.put(id, new RuleEvaluator.Doc(name, d.filename, d.hasContent(), content, eidas));
        }
        detach(rule);
        return new Work(rule, docs, signature(r, docIds));
    }

    private static final Work SKIP = new Work(null, Map.of(), null);

    /** Loads the whole rule tree while the session is open; the worker reads it after the transaction. */
    private static void detach(RequestRuleEntity rule) {
        rule.children.forEach(EvaluationService::detach);
    }

    static String signature(RequestEntity r, Set<UUID> docIds) {
        return docIds.stream()
                .sorted()
                .map(id -> {
                    RequestDocumentEntity d = r.document(id);
                    return id + ":" + (d == null ? "-" : d.contentVersion);
                })
                .collect(Collectors.joining(","));
    }

    void store(UUID requestId, UUID ruleId, RuleEvaluator.Outcome o, String signature) {
        RequestEntity r = requests.findById(requestId).orElse(null);
        if (r == null || r.status != RequestStatus.EVALUATING) {
            return;
        }
        r.rules.stream()
                .filter(x -> x.id.equals(ruleId) && x.status == ExecutionStatus.IN_PROGRESS)
                .findFirst()
                .ifPresent(rule -> {
                    rule.status = o.status();
                    rule.remarks = mapper.remarksJson(o.remarks());
                    rule.executionEnd = lifecycle.now();
                    rule.evaluatedSignature = signature;
                });
        requests.saveAndFlush(r);
    }

    /** Settles the outcome once no execution is running (D8, first match wins). */
    void settle(UUID requestId) {
        RequestEntity r = requests.findById(requestId).orElse(null);
        if (r == null || r.status != RequestStatus.EVALUATING) {
            return;
        }
        for (RequestRuleEntity rule : r.rules) {
            if (rule.status == ExecutionStatus.IN_PROGRESS || rule.status == ExecutionStatus.NOT_EXECUTED) {
                return;
            }
        }
        RequestStatus next = outcome(r.rules);
        if (next == RequestStatus.APPROVED) {
            try {
                approval.provision(r);
                lifecycle.move(r, RequestStatus.APPROVED, Actor.SYSTEM, true);
            } catch (DependencyException e) {
                LOG.warn("Automatic approval of request {} failed: {}", requestId, e.getMessage());
                lifecycle.move(r, RequestStatus.IN_REVIEW, Actor.SYSTEM);
            }
        } else {
            lifecycle.move(r, next, Actor.SYSTEM);
        }
        requests.saveAndFlush(r);
    }

    /** The outcome table of D8 as settled. */
    public static RequestStatus outcome(List<RequestRuleEntity> rules) {
        boolean requiredRejected = rules.stream().anyMatch(x -> x.required && x.status == ExecutionStatus.REJECTED);
        if (requiredRejected) {
            return RequestStatus.IN_PROGRESS;
        }
        if (rules.stream().anyMatch(x -> x.status == ExecutionStatus.FAULT)) {
            return RequestStatus.IN_REVIEW;
        }
        boolean allSuccess = !rules.isEmpty() && rules.stream().allMatch(x -> x.status == ExecutionStatus.SUCCESS);
        if (allSuccess && rules.stream().anyMatch(x -> x.forApproval)) {
            return RequestStatus.APPROVED;
        }
        return RequestStatus.IN_REVIEW;
    }

    /** Moves a request stuck in EVALUATING to IN_REVIEW; running executions become FAULT (D7, SIMPL-12206). */
    public boolean recoverStuck(UUID requestId, java.time.Instant before) {
        RequestEntity r = requests.findById(requestId).orElse(null);
        if (r == null || r.status != RequestStatus.EVALUATING || !r.lastStatusUpdateAt.isBefore(before)) {
            return false;
        }
        var now = lifecycle.now();
        for (RequestRuleEntity rule : r.rules) {
            if (rule.status == ExecutionStatus.IN_PROGRESS || rule.status == ExecutionStatus.NOT_EXECUTED) {
                rule.status = ExecutionStatus.FAULT;
                rule.executionEnd = now;
                rule.remarks = mapper.remarksJson(
                        List.of(new RemarkDto("TIMEOUT", "The evaluation did not finish in time", rule.name)));
            }
        }
        lifecycle.move(r, RequestStatus.IN_REVIEW, Actor.SYSTEM);
        requests.saveAndFlush(r);
        return true;
    }
}
