package eu.simpl.onboarding.service;

import eu.simpl.onboarding.domain.EidasCondition;
import eu.simpl.onboarding.domain.ExecutionStatus;
import eu.simpl.onboarding.domain.RuleOutcomes;
import eu.simpl.onboarding.eidas.EidasDocument;
import eu.simpl.onboarding.integration.Json;
import eu.simpl.onboarding.integration.ValidationService;
import eu.simpl.onboarding.store.Db;
import eu.simpl.onboarding.store.RequestStore;
import eu.simpl.onboarding.store.RequestStore.DocumentRow;
import eu.simpl.onboarding.store.RequestStore.ExecutionRow;
import eu.simpl.onboarding.store.RequestStore.SnapshotRule;
import eu.simpl.onboarding.web.TraceContext;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Runs rule evaluations asynchronously (D8) on a bounded pool: at most 8 threads and 1,000 queued requests (Q3). A
 * request that cannot be queued stays EVALUATING and the stuck job moves it to review (Q7).
 */
@Component
public class Evaluator {

    private static final Logger LOG = LoggerFactory.getLogger(Evaluator.class);

    private final RequestStore store;
    private final ValidationService validation;
    private final WorkflowService workflow;
    private final ThreadPoolExecutor pool;
    private final MeterRegistry meters;

    public Evaluator(RequestStore store, ValidationService validation, WorkflowService workflow, MeterRegistry meters) {
        this.store = store;
        this.validation = validation;
        this.workflow = workflow;
        this.meters = meters;
        this.pool = new ThreadPoolExecutor(8, 8, 60, TimeUnit.SECONDS, new ArrayBlockingQueue<>(1000), r -> {
            Thread t = new Thread(r, "rule-evaluator");
            t.setDaemon(true);
            return t;
        });
    }

    @PreDestroy
    void stop() {
        pool.shutdownNow();
    }

    public void dispatch(UUID requestId) {
        String trace = TraceContext.current();
        try {
            pool.execute(() -> {
                TraceContext.startNew();
                try {
                    evaluate(requestId);
                } catch (RuntimeException e) {
                    LOG.error("Evaluation of request {} failed", requestId, e);
                    meters.counter("onboarding.evaluation.failures").increment();
                } finally {
                    org.slf4j.MDC.clear();
                }
            });
        } catch (RejectedExecutionException e) {
            LOG.warn("Evaluation queue full; request {} waits for the stuck job (trace {})", requestId, trace);
            meters.counter("onboarding.evaluation.rejected").increment();
        }
    }

    void evaluate(UUID requestId) {
        List<SnapshotRule> rules = store.rules(List.of(requestId));
        WorkflowService.RuleTree tree = new WorkflowService.RuleTree(rules);
        Map<UUID, SnapshotRule> byId = new HashMap<>();
        rules.forEach(r -> byId.put(r.id(), r));
        Map<UUID, DocumentRow> docs = new HashMap<>();
        store.documents(List.of(requestId)).forEach(d -> docs.put(d.id(), d));
        for (ExecutionRow e : store.executions(List.of(requestId))) {
            SnapshotRule root = byId.get(e.requestRuleId());
            if (e.status() != ExecutionStatus.IN_PROGRESS || root == null) {
                continue;
            }
            List<Map<String, String>> remarks = new ArrayList<>();
            ExecutionStatus status;
            try {
                status = run(root, tree, docs, remarks);
            } catch (RuntimeException ex) {
                LOG.warn(
                        "Rule {} of request {} failed: {}",
                        root.name(),
                        requestId,
                        ex.getClass().getSimpleName());
                status = ExecutionStatus.FAULT;
                remarks.add(remark("EVALUATION_ERROR", "The rule could not be evaluated", root.name()));
            }
            store.finishExecution(
                    e.id(), e.attempt(), status, Json.string(remarks), tree.fingerprint(root, docs), Db.now());
            meters.counter("onboarding.rule.executions", "status", status.name())
                    .increment();
        }
        workflow.completeIfDone(requestId);
    }

    ExecutionStatus run(
            SnapshotRule rule,
            WorkflowService.RuleTree tree,
            Map<UUID, DocumentRow> docs,
            List<Map<String, String>> remarks) {
        return switch (rule.type()) {
            case COMPOSITE -> {
                List<ExecutionStatus> children = new ArrayList<>();
                for (SnapshotRule child : tree.children(rule.id())) {
                    children.add(run(child, tree, docs, remarks));
                }
                yield RuleOutcomes.combine(rule.strategy(), children);
            }
            case DOCUMENT_PRESENCE_CHECK -> presence(rule, docs.get(rule.documentId()), remarks);
            case DOCUMENT_CONTENT_CHECK -> content(rule, docs.get(rule.documentId()), remarks);
            case EIDAS -> eidas(rule, docs.get(rule.documentId()), remarks);
        };
    }

    private static ExecutionStatus presence(SnapshotRule rule, DocumentRow doc, List<Map<String, String>> remarks) {
        if (doc != null && doc.hasContent()) {
            return ExecutionStatus.SUCCESS;
        }
        remarks.add(remark("DOCUMENT_MISSING", "The document has no content", rule.name()));
        return ExecutionStatus.REJECTED;
    }

    private ExecutionStatus content(SnapshotRule rule, DocumentRow doc, List<Map<String, String>> remarks) {
        if (doc == null || !doc.hasContent()) {
            remarks.add(remark("DOCUMENT_MISSING", "The document has no content", rule.name()));
            return ExecutionStatus.REJECTED;
        }
        byte[] content = store.content(doc.id());
        ValidationService.Outcome outcome = validation.validate(
                rule.validationUri(),
                doc.id(),
                doc.filename(),
                doc.mimeValue(),
                content == null ? new byte[0] : content);
        outcome.remarks().forEach(r -> remarks.add(remark(r.code(), r.message(), rule.name())));
        return outcome.status();
    }

    private ExecutionStatus eidas(SnapshotRule rule, DocumentRow doc, List<Map<String, String>> remarks) {
        if (doc == null || !doc.hasContent()) {
            remarks.add(remark("EIDAS_DOCUMENT_MISSING", "No eIDAS document has been fetched", rule.name()));
            return ExecutionStatus.REJECTED;
        }
        if (!Boolean.TRUE.equals(doc.signatureVerified())) {
            remarks.add(remark(
                    "EIDAS_SIGNATURE_INVALID", "The eIDAS document signature could not be verified", rule.name()));
            return ExecutionStatus.FAULT;
        }
        Optional<EidasDocument> parsed = EidasDocument.parse(store.content(doc.id()));
        if (parsed.isEmpty()) {
            remarks.add(remark("EIDAS_DOCUMENT_INVALID", "The eIDAS document cannot be read", rule.name()));
            return ExecutionStatus.FAULT;
        }
        Optional<EidasDocument.Value> value = parsed.get().find(rule.eidasAttributeUri(), null);
        boolean ok = value.isPresent()
                && value.get().values().stream().anyMatch(v -> !v.isEmpty())
                && (rule.condition() != EidasCondition.CONTAINS
                        || value.get().values().stream().anyMatch(v -> v.contains(rule.eidasValue())));
        if (ok) {
            return ExecutionStatus.SUCCESS;
        }
        remarks.add(remark(
                "EIDAS_CONDITION_NOT_MET",
                rule.condition() == EidasCondition.CONTAINS
                        ? "The eIDAS attribute does not contain the expected value"
                        : "The eIDAS attribute is not present",
                rule.name()));
        return ExecutionStatus.REJECTED;
    }

    private static Map<String, String> remark(String code, String message, String ruleName) {
        Map<String, String> r = new HashMap<>();
        if (code != null) {
            r.put("code", code);
        }
        r.put("message", message);
        r.put("ruleName", ruleName);
        return r;
    }
}
