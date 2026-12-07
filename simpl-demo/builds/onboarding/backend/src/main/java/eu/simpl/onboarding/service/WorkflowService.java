package eu.simpl.onboarding.service;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.ExecutionStatus;
import eu.simpl.onboarding.domain.RequestAction;
import eu.simpl.onboarding.domain.RequestStateMachine;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.domain.RuleOutcomes;
import eu.simpl.onboarding.integration.Dependencies;
import eu.simpl.onboarding.integration.Json;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.store.Db;
import eu.simpl.onboarding.store.RequestStore;
import eu.simpl.onboarding.store.RequestStore.DocumentRow;
import eu.simpl.onboarding.store.RequestStore.ExecutionRow;
import eu.simpl.onboarding.store.RequestStore.RequestRow;
import eu.simpl.onboarding.store.RequestStore.SnapshotRule;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.JsonBody;
import eu.simpl.onboarding.web.ProblemType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** The state machine of D7 in action: submit, review decisions, evaluation end, approval saga and job transitions. */
@Service
public class WorkflowService {

    private static final Logger LOG = LoggerFactory.getLogger(WorkflowService.class);
    public static final String CLOSED_BY_INACTIVITY = "Closed due to inactivity";

    private final RequestStore store;
    private final RequestAccess access;
    private final RequestViews views;
    private final Dependencies dependencies;
    private final Mailer mailer;
    private final BusinessLog log;
    private final TransactionTemplate tx;
    private final OnboardingProperties props;
    private final Evaluator evaluator;

    public WorkflowService(
            RequestStore store,
            RequestAccess access,
            RequestViews views,
            Dependencies dependencies,
            Mailer mailer,
            BusinessLog log,
            TransactionTemplate tx,
            OnboardingProperties props,
            @Lazy Evaluator evaluator) {
        this.store = store;
        this.access = access;
        this.views = views;
        this.dependencies = dependencies;
        this.mailer = mailer;
        this.log = log;
        this.tx = tx;
        this.props = props;
        this.evaluator = evaluator;
    }

    // Transitions

    /** Applies one transition to the locked row; the optimistic lock guards status changes (D61). */
    RequestRow transition(
            RequestRow r, RequestAction action, BusinessLog.Actor actor, String cause, UUID participantId) {
        RequestStatus to =
                RequestStateMachine.next(r.status(), action).orElseThrow(ApiException::operationNotPermitted);
        Instant now = Db.now();
        if (!store.changeStatus(r, to, cause, participantId == null ? r.participantId() : participantId, now)) {
            throw new ApiException(ProblemType.INVALID_STATE, "The onboarding request was changed at the same time");
        }
        RequestRow updated = store.find(r.id()).orElseThrow();
        log.statusChanged(actor, RequestService.facts(updated), r.status(), to);
        notifyChange(updated, action);
        return updated;
    }

    private void notifyChange(RequestRow r, RequestAction action) {
        switch (r.status()) {
            case IN_REVIEW -> mailer.readyForReview(r);
            case APPROVED -> {
                mailer.applicantStatus(r, RequestStatus.APPROVED, null);
                if (action == RequestAction.AUTOMATIC_APPROVAL) {
                    mailer.automaticallyApproved(r);
                }
            }
            case REJECTED -> mailer.applicantStatus(r, RequestStatus.REJECTED, r.rejectionCause());
            case IN_PROGRESS -> mailer.applicantStatus(r, RequestStatus.IN_PROGRESS, null);
            default -> {}
        }
    }

    private static BusinessLog.Actor user(Caller caller) {
        return BusinessLog.Actor.user(caller.username());
    }

    // Submit (D7, D8, D9, D15)

    public Obj submit(Caller caller, UUID id) {
        RequestRow result = tx.execute(status -> {
            RequestRow r = access.lockOwned(caller, id);
            if (r.status() != RequestStatus.IN_PROGRESS) {
                throw ApiException.operationNotPermitted();
            }
            if (r.submitCount() >= props.maxSubmissionsPerRequest()) {
                throw new ApiException(
                        ProblemType.LIMIT_REACHED,
                        "A request can be submitted at most " + props.maxSubmissionsPerRequest() + " times");
            }
            List<DocumentRow> documents = store.documents(List.of(id));
            if (documents.stream().anyMatch(d -> d.mandatory() && !d.hasContent())) {
                throw ApiException.precondition("Missing mandatory documents");
            }
            store.incrementSubmitCount(id);
            List<UUID> toRun = executionsToRun(r, documents);
            if (toRun.isEmpty()) {
                return transition(r, RequestAction.SUBMIT_TO_REVIEW, user(caller), null, null);
            }
            RequestRow updated = transition(r, RequestAction.SUBMIT_TO_EVALUATION, user(caller), null, null);
            dispatchAfterCommit(id);
            return updated;
        });
        return views.one(result);
    }

    /** Marks the executions that must run (D8) as IN_PROGRESS with a new attempt; returns their rule ids. */
    private List<UUID> executionsToRun(RequestRow r, List<DocumentRow> documents) {
        List<SnapshotRule> rules = store.rules(List.of(r.id()));
        Map<UUID, ExecutionRow> byRule = new HashMap<>();
        store.executions(List.of(r.id())).forEach(e -> byRule.put(e.requestRuleId(), e));
        Map<UUID, DocumentRow> docs = new HashMap<>();
        documents.forEach(d -> docs.put(d.id(), d));
        RuleTree tree = new RuleTree(rules);
        List<UUID> toRun = new ArrayList<>();
        Instant now = Db.now();
        for (SnapshotRule root : tree.roots()) {
            ExecutionRow e = byRule.get(root.id());
            String fingerprint = tree.fingerprint(root, docs);
            boolean run = e == null || RuleOutcomes.mustRunOnSubmit(e.status()) || !fingerprint.equals(e.fingerprint());
            if (run) {
                store.upsertExecution(new ExecutionRow(
                        e == null ? UUID.randomUUID() : e.id(),
                        r.id(),
                        root.id(),
                        ExecutionStatus.IN_PROGRESS,
                        null,
                        now,
                        null,
                        e == null ? null : e.fingerprint(),
                        UUID.randomUUID()));
                toRun.add(root.id());
            }
        }
        return toRun;
    }

    private void dispatchAfterCommit(UUID requestId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                evaluator.dispatch(requestId);
            }
        });
    }

    // NOTARY decisions (D7, D17)

    public Obj requestRevision(Caller caller, UUID id) {
        return views.one(tx.execute(
                s -> transition(access.lockAny(id), RequestAction.REQUEST_REVISION, user(caller), null, null)));
    }

    public Obj reject(Caller caller, UUID id, byte[] body) {
        JsonBody json = JsonBody.object(body).only("rejectionCause");
        String cause = json.requiredString("rejectionCause", 1, 255);
        return views.one(
                tx.execute(s -> transition(access.lockAny(id), RequestAction.REJECT, user(caller), cause, null)));
    }

    public void evaluateFaultRules(Caller caller, UUID id) {
        tx.executeWithoutResult(s -> {
            RequestRow r = access.lockAny(id);
            if (r.status() != RequestStatus.IN_REVIEW) {
                throw ApiException.operationNotPermitted();
            }
            List<ExecutionRow> faults = store.executions(List.of(id)).stream()
                    .filter(e -> e.status() == ExecutionStatus.FAULT)
                    .toList();
            if (faults.isEmpty()) {
                throw ApiException.precondition("Validation rule executions in FAULT status not found");
            }
            Instant now = Db.now();
            for (ExecutionRow e : faults) {
                store.upsertExecution(new ExecutionRow(
                        e.id(),
                        id,
                        e.requestRuleId(),
                        ExecutionStatus.IN_PROGRESS,
                        null,
                        now,
                        null,
                        e.fingerprint(),
                        UUID.randomUUID()));
            }
            transition(r, RequestAction.RETRY_FAULT_RULES, user(caller), null, null);
            dispatchAfterCommit(id);
        });
    }

    public Obj approve(Caller caller, UUID id) {
        RequestRow r = access.any(id);
        if (r.status() != RequestStatus.IN_REVIEW) {
            throw ApiException.operationNotPermitted();
        }
        List<String> codes = store.identityAttributes(id);
        if (codes.isEmpty()) {
            throw ApiException.precondition("At least one identity attribute is required to approve the request");
        }
        return views.one(approveSaga(r, codes, user(caller), RequestAction.APPROVE));
    }

    /**
     * D17 and D70: create the participant (idempotent by request id), assign the identity attributes, then commit
     * APPROVED. A failed step compensates the earlier ones; a lost race answers 409.
     */
    RequestRow approveSaga(RequestRow r, List<String> codes, BusinessLog.Actor actor, RequestAction action) {
        Optional<String> unknown = unknownCode(codes);
        if (unknown.isPresent()) {
            throw ApiException.precondition("Unknown identity attribute code: " + unknown.get());
        }
        UUID participantId = dependencies.createParticipant(
                r.id(), r.organization(), r.contactEmail(), r.participantType().name());
        try {
            dependencies.assignIdentityAttributes(participantId, codes);
        } catch (ApiException e) {
            compensate(r.id(), participantId, false);
            throw e;
        }
        try {
            return tx.execute(s -> {
                RequestRow locked = store.lock(r.id())
                        .orElseThrow(() -> new ApiException(ProblemType.INVALID_STATE, "The request no longer exists"));
                if (locked.version() != r.version()) {
                    throw new ApiException(
                            ProblemType.INVALID_STATE, "The onboarding request was changed at the same time");
                }
                return transition(locked, action, actor, null, participantId);
            });
        } catch (ApiException e) {
            compensate(r.id(), participantId, true);
            throw new ApiException(ProblemType.INVALID_STATE, e.getMessage(), e);
        } catch (RuntimeException e) {
            compensate(r.id(), participantId, true);
            throw e;
        }
    }

    private Optional<String> unknownCode(List<String> codes) {
        var known = dependencies.identityAttributeCatalogue();
        return codes.stream().filter(c -> !known.contains(c)).findFirst();
    }

    private void compensate(UUID requestId, UUID participantId, boolean resetAttributes) {
        try {
            if (resetAttributes) {
                dependencies.assignIdentityAttributes(participantId, List.of());
            }
            dependencies.deleteParticipant(participantId);
        } catch (RuntimeException e) {
            LOG.error("Compensation failed for onboarding request {} and participant {}", requestId, participantId);
        }
    }

    // Evaluation end (D8)

    /** Called by the evaluator when an evaluation pass ends: decides the outcome once every execution has ended. */
    public void completeIfDone(UUID requestId) {
        RequestRow approvalCandidate = tx.execute(s -> {
            Optional<RequestRow> found = store.lock(requestId);
            if (found.isEmpty() || found.get().status() != RequestStatus.EVALUATING) {
                return null;
            }
            RequestRow r = found.get();
            List<ExecutionRow> executions = store.executions(List.of(requestId));
            if (executions.stream()
                    .anyMatch(e ->
                            e.status() == ExecutionStatus.IN_PROGRESS || e.status() == ExecutionStatus.NOT_EXECUTED)) {
                return null;
            }
            Map<UUID, SnapshotRule> rules = new HashMap<>();
            store.rules(List.of(requestId)).forEach(x -> rules.put(x.id(), x));
            List<RuleOutcomes.Finished> finished = executions.stream()
                    .filter(e -> rules.containsKey(e.requestRuleId()))
                    .map(e -> new RuleOutcomes.Finished(
                            e.status(),
                            rules.get(e.requestRuleId()).required(),
                            rules.get(e.requestRuleId()).forApproval()))
                    .toList();
            boolean hasAttributes = !store.identityAttributes(requestId).isEmpty();
            RequestAction outcome = RuleOutcomes.outcome(finished, hasAttributes);
            if (outcome == RequestAction.AUTOMATIC_APPROVAL) {
                return r;
            }
            transition(r, outcome, BusinessLog.Actor.SYSTEM, null, null);
            return null;
        });
        if (approvalCandidate != null) {
            automaticApproval(approvalCandidate);
        }
    }

    private void automaticApproval(RequestRow r) {
        try {
            approveSaga(
                    r, store.identityAttributes(r.id()), BusinessLog.Actor.SYSTEM, RequestAction.AUTOMATIC_APPROVAL);
        } catch (RuntimeException e) {
            LOG.warn("Automatic approval of {} failed; the request goes to review", r.id());
            tx.executeWithoutResult(s -> store.lock(r.id())
                    .filter(x -> x.status() == RequestStatus.EVALUATING)
                    .ifPresent(x ->
                            transition(x, RequestAction.EVALUATION_TO_REVIEW, BusinessLog.Actor.SYSTEM, null, null)));
        }
    }

    // Jobs (D7, D12)

    /** Stuck evaluation: unfinished executions become FAULT and the request goes to review. */
    public void releaseStuck(UUID requestId, Instant olderThan) {
        tx.executeWithoutResult(s -> store.lock(requestId)
                .filter(r -> r.status() == RequestStatus.EVALUATING
                        && r.lastStatusUpdateAt().isBefore(olderThan))
                .ifPresent(r -> {
                    store.faultUnfinished(
                            requestId,
                            Json.string(List.of(Map.of(
                                    "code", "EVALUATION_TIMEOUT", "message", "The evaluation did not end in time"))),
                            Db.now());
                    transition(r, RequestAction.STUCK_EVALUATION, BusinessLog.Actor.SYSTEM, null, null);
                }));
    }

    public void expire(UUID requestId) {
        tx.executeWithoutResult(s -> store.lock(requestId)
                .filter(r -> r.status() == RequestStatus.IN_PROGRESS && expired(r))
                .ifPresent(r ->
                        transition(r, RequestAction.EXPIRE, BusinessLog.Actor.SYSTEM, CLOSED_BY_INACTIVITY, null)));
    }

    private boolean expired(RequestRow r) {
        Instant end = r.lastStatusUpdateAt()
                .plus(r.expirationUnit().lengthOf(r.expirationTimeframe(), props.expiryHourLength()));
        return end.isBefore(Instant.now());
    }

    /** The snapshot rules of one request as a tree. */
    static final class RuleTree {
        private final Map<UUID, List<SnapshotRule>> byParent = new HashMap<>();

        RuleTree(List<SnapshotRule> rules) {
            rules.forEach(r -> byParent.computeIfAbsent(r.parentId(), k -> new ArrayList<>())
                    .add(r));
        }

        List<SnapshotRule> roots() {
            return byParent.getOrDefault(null, List.of());
        }

        List<SnapshotRule> children(UUID id) {
            return byParent.getOrDefault(id, List.of());
        }

        /** Digest of the content of every document the rule tree reads (D8: changed content re-runs the rule). */
        String fingerprint(SnapshotRule root, Map<UUID, DocumentRow> docs) {
            TreeMap<String, String> parts = new TreeMap<>();
            collect(root, docs, parts);
            return RequestService.sha256(parts.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }

        private void collect(SnapshotRule rule, Map<UUID, DocumentRow> docs, TreeMap<String, String> parts) {
            if (rule.documentId() != null) {
                DocumentRow d = docs.get(rule.documentId());
                parts.put(
                        rule.documentId().toString(), d == null ? "-" : d.contentHash() + ":" + d.signatureVerified());
            }
            children(rule.id()).forEach(c -> collect(c, docs, parts));
        }
    }
}
