package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.client.DocumentValidationClient;
import eu.europa.ec.simpl.onboarding.domain.CompositeStrategy;
import eu.europa.ec.simpl.onboarding.domain.EidasCondition;
import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.eidas.EidasCatalogue;
import eu.europa.ec.simpl.onboarding.eidas.EidasDocumentParser;
import eu.europa.ec.simpl.onboarding.logging.BusinessLog;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestRepository;
import eu.europa.ec.simpl.onboarding.persistence.RequestDocumentEntity;
import eu.europa.ec.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.europa.ec.simpl.onboarding.persistence.RuleSnapshotEntity;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

/**
 * Runs the rule executions of a request in EVALUATING and decides the outcome (D8 as settled):
 *
 * <ol>
 *   <li>any required rule REJECTED: IN_PROGRESS (temporarily rejected);
 *   <li>any FAULT: IN_REVIEW;
 *   <li>all SUCCESS and at least one forApproval rule: automatic approval (D17), IN_REVIEW if it fails;
 *   <li>otherwise IN_REVIEW.
 * </ol>
 *
 * Composite ALL: REJECTED over FAULT over SUCCESS; AT_LEAST_ONE: SUCCESS over REJECTED over FAULT. Remote calls run
 * outside a transaction; results for a request that was deleted or moved on meanwhile are discarded (D13).
 */
@Service
public class EvaluationEngine {

    private static final Logger LOG = LoggerFactory.getLogger(EvaluationEngine.class);

    record Doc(UUID id, String name, byte[] content) {}

    record Work(UUID executionId, RuleDefinition definition, String ruleName) {}

    record Outcome(ExecutionStatus status, List<Dtos.Remark> remarks) {}

    private final OnboardingRequestRepository requests;
    private final DocumentValidationClient validator;
    private final EidasDocumentParser eidasParser;
    private final EidasCatalogue catalogue;
    private final ApprovalService approval;
    private final Transitions transitions;
    private final ObjectMapper mapper;
    private final TransactionTemplate tx;
    private final Clock clock;

    public EvaluationEngine(
            OnboardingRequestRepository requests,
            DocumentValidationClient validator,
            EidasDocumentParser eidasParser,
            EidasCatalogue catalogue,
            ApprovalService approval,
            Transitions transitions,
            ObjectMapper mapper,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.requests = requests;
        this.validator = validator;
        this.eidasParser = eidasParser;
        this.catalogue = catalogue;
        this.approval = approval;
        this.transitions = transitions;
        this.mapper = mapper;
        this.tx = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onEvaluationRequested(EvaluationRequested event) {
        try {
            run(event.requestId());
        } catch (RuntimeException e) {
            LOG.atError()
                    .addKeyValue("onboardingRequestId", event.requestId().toString())
                    .setCause(e)
                    .log("Rule evaluation failed; the stuck evaluation job will move the request to IN_REVIEW");
        }
    }

    public void run(UUID requestId) {
        Map<UUID, Doc> docs = new HashMap<>();
        List<Work> work = new ArrayList<>();
        Boolean evaluating = tx.execute(status -> {
            Optional<OnboardingRequestEntity> found = requests.findById(requestId);
            if (found.isEmpty() || found.get().getStatus() != RequestStatus.EVALUATING) {
                return false;
            }
            OnboardingRequestEntity r = found.get();
            for (RequestDocumentEntity d : r.getDocuments()) {
                String name = d.getFilename() != null ? d.getFilename() : d.getDescription();
                docs.put(d.getId(), new Doc(d.getId(), name, d.hasContent() ? d.getContent() : null));
            }
            for (RuleSnapshotEntity s : r.getRuleSnapshots()) {
                RuleExecutionEntity e = s.getExecution();
                if (e != null && e.getStatus() == ExecutionStatus.IN_PROGRESS) {
                    work.add(new Work(
                            e.getId(), mapper.readValue(s.getDefinition(), RuleDefinition.class), s.getName()));
                }
            }
            return true;
        });
        if (!Boolean.TRUE.equals(evaluating)) {
            return;
        }
        Map<UUID, Outcome> results = new HashMap<>();
        for (Work w : work) {
            Outcome o;
            try {
                o = evaluate(w.definition(), docs);
            } catch (RuntimeException e) {
                o = new Outcome(
                        ExecutionStatus.FAULT,
                        List.of(new Dtos.Remark("FAULT", "Technical failure during evaluation", w.ruleName())));
            }
            results.put(w.executionId(), o);
        }
        Boolean approve = tx.execute(status -> finish(requestId, results));
        if (Boolean.TRUE.equals(approve)) {
            autoApprove(requestId);
        }
    }

    /** Stores the results and moves the request; answers true when an automatic approval should be attempted. */
    private boolean finish(UUID requestId, Map<UUID, Outcome> results) {
        Optional<OnboardingRequestEntity> found = requests.findById(requestId);
        if (found.isEmpty() || found.get().getStatus() != RequestStatus.EVALUATING) {
            return false;
        }
        OnboardingRequestEntity r = found.get();
        var now = clock.instant();
        for (RuleSnapshotEntity s : r.getRuleSnapshots()) {
            RuleExecutionEntity e = s.getExecution();
            if (e == null) {
                continue;
            }
            Outcome o = results.get(e.getId());
            if (o != null && e.getStatus() == ExecutionStatus.IN_PROGRESS) {
                List<Dtos.Remark> remarks = o.remarks().stream()
                        .map(x -> new Dtos.Remark(
                                x.code(), x.message(), x.ruleName() == null ? s.getName() : x.ruleName()))
                        .toList();
                e.finish(o.status(), remarks.isEmpty() ? null : mapper.writeValueAsString(remarks), now);
            }
        }
        boolean requiredRejected = false;
        boolean anyFault = false;
        boolean allSuccess = true;
        boolean anyForApproval = false;
        for (RuleSnapshotEntity s : r.getRuleSnapshots()) {
            ExecutionStatus st = s.getExecution() == null
                    ? ExecutionStatus.NOT_EXECUTED
                    : s.getExecution().getStatus();
            if (st == ExecutionStatus.REJECTED && s.isRequired()) {
                requiredRejected = true;
            }
            if (st == ExecutionStatus.FAULT || st == ExecutionStatus.IN_PROGRESS) {
                anyFault = true;
            }
            if (st != ExecutionStatus.SUCCESS) {
                allSuccess = false;
            }
            if (s.isForApproval()) {
                anyForApproval = true;
            }
        }
        if (requiredRejected) {
            transitions.move(r, RequestStatus.IN_PROGRESS, BusinessLog.Actor.SYSTEM);
            return false;
        }
        if (anyFault) {
            transitions.move(r, RequestStatus.IN_REVIEW, BusinessLog.Actor.SYSTEM);
            return false;
        }
        if (allSuccess && anyForApproval) {
            return true;
        }
        transitions.move(r, RequestStatus.IN_REVIEW, BusinessLog.Actor.SYSTEM);
        return false;
    }

    private void autoApprove(UUID requestId) {
        try {
            tx.executeWithoutResult(status -> {
                OnboardingRequestEntity r = requests.findById(requestId).orElse(null);
                if (r == null || r.getStatus() != RequestStatus.EVALUATING) {
                    return;
                }
                UUID participantId = approval.createParticipant(r, null);
                r.setParticipantId(participantId);
                transitions.move(r, RequestStatus.APPROVED, BusinessLog.Actor.SYSTEM, true);
            });
        } catch (RuntimeException e) {
            LOG.atWarn()
                    .addKeyValue("onboardingRequestId", requestId.toString())
                    .log("Automatic approval failed ({}); the request goes to IN_REVIEW", e.getMessage());
            tx.executeWithoutResult(status -> requests.findById(requestId)
                    .filter(r -> r.getStatus() == RequestStatus.EVALUATING)
                    .ifPresent(r -> transitions.move(r, RequestStatus.IN_REVIEW, BusinessLog.Actor.SYSTEM)));
        }
    }

    Outcome evaluate(RuleDefinition d, Map<UUID, Doc> docs) {
        return switch (d.type()) {
            case DOCUMENT_PRESENCE_CHECK -> {
                Doc doc = d.documentId() == null ? null : docs.get(d.documentId());
                yield doc != null && doc.content() != null
                        ? new Outcome(ExecutionStatus.SUCCESS, List.of())
                        : rejected("DOCUMENT_MISSING", "The document has no content", d);
            }
            case DOCUMENT_CONTENT_CHECK -> {
                Doc doc = d.documentId() == null ? null : docs.get(d.documentId());
                if (doc == null || doc.content() == null) {
                    yield rejected("DOCUMENT_MISSING", "The document has no content", d);
                }
                DocumentValidationClient.Result result =
                        validator.validate(d.validationUri(), doc.name(), doc.content());
                List<Dtos.Remark> remarks = result.remarks().stream()
                        .map(x -> new Dtos.Remark(x.code(), x.message(), d.name()))
                        .toList();
                yield new Outcome(
                        switch (result.outcome()) {
                            case SUCCESS -> ExecutionStatus.SUCCESS;
                            case REJECTED -> ExecutionStatus.REJECTED;
                            case FAULT -> ExecutionStatus.FAULT;
                        },
                        remarks);
            }
            case EIDAS -> eidas(d, docs);
            case COMPOSITE -> composite(d, docs);
        };
    }

    private Outcome eidas(RuleDefinition d, Map<UUID, Doc> docs) {
        Doc doc = d.documentId() == null ? null : docs.get(d.documentId());
        if (doc == null || doc.content() == null) {
            return rejected("EIDAS_DOCUMENT_MISSING", "No eIDAS document has been fetched", d);
        }
        String attributeName = catalogue
                .byId(d.eidasAttributeId())
                .map(a -> a.friendlyName())
                .orElse(String.valueOf(d.eidasAttributeId()));
        String value = eidasParser.values(doc.content()).get(d.eidasAttributeId());
        if (d.condition() == EidasCondition.IS_PRESENT) {
            return value != null && !value.isEmpty()
                    ? new Outcome(ExecutionStatus.SUCCESS, List.of())
                    : rejected(
                            "EIDAS_ATTRIBUTE_MISSING", "The eIDAS attribute " + attributeName + " is not present", d);
        }
        String expected = d.value() == null ? "" : d.value();
        return value != null && value.contains(expected)
                ? new Outcome(ExecutionStatus.SUCCESS, List.of())
                : rejected(
                        "EIDAS_ATTRIBUTE_MISMATCH",
                        "The eIDAS attribute " + attributeName + " does not contain the expected value",
                        d);
    }

    private Outcome composite(RuleDefinition d, Map<UUID, Doc> docs) {
        List<Outcome> children = new ArrayList<>();
        for (RuleDefinition c : d.children() == null ? List.<RuleDefinition>of() : d.children()) {
            children.add(evaluate(c, docs));
        }
        List<Dtos.Remark> remarks = new ArrayList<>();
        children.forEach(o -> remarks.addAll(o.remarks()));
        boolean anySuccess = children.stream().anyMatch(o -> o.status() == ExecutionStatus.SUCCESS);
        boolean anyRejected = children.stream().anyMatch(o -> o.status() == ExecutionStatus.REJECTED);
        boolean anyFault = children.stream().anyMatch(o -> o.status() == ExecutionStatus.FAULT);
        ExecutionStatus status;
        if (d.strategy() == CompositeStrategy.AT_LEAST_ONE) {
            status = anySuccess
                    ? ExecutionStatus.SUCCESS
                    : anyRejected ? ExecutionStatus.REJECTED : ExecutionStatus.FAULT;
        } else {
            status = anyRejected
                    ? ExecutionStatus.REJECTED
                    : anyFault || children.isEmpty() ? ExecutionStatus.FAULT : ExecutionStatus.SUCCESS;
        }
        return new Outcome(status, status == ExecutionStatus.SUCCESS ? List.of() : remarks);
    }

    private static Outcome rejected(String code, String message, RuleDefinition d) {
        return new Outcome(ExecutionStatus.REJECTED, List.of(new Dtos.Remark(code, message, d.name())));
    }
}
