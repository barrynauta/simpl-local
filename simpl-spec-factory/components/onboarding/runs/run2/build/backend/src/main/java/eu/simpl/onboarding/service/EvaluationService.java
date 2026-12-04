package eu.simpl.onboarding.service;

import eu.simpl.onboarding.api.Dtos.RemarkDto;
import eu.simpl.onboarding.client.ValidationServiceClient;
import eu.simpl.onboarding.domain.Enums.Condition;
import eu.simpl.onboarding.domain.Enums.ExecutionStatus;
import eu.simpl.onboarding.domain.Enums.RequestStatus;
import eu.simpl.onboarding.domain.Enums.RuleType;
import eu.simpl.onboarding.domain.Enums.Strategy;
import eu.simpl.onboarding.domain.Evaluation;
import eu.simpl.onboarding.domain.ReferenceData;
import eu.simpl.onboarding.domain.RuleSnapshot;
import eu.simpl.onboarding.eidas.EidasDocuments;
import eu.simpl.onboarding.persistence.DocumentContentEntity;
import eu.simpl.onboarding.persistence.DocumentEntity;
import eu.simpl.onboarding.persistence.MimeTypeEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RuleExecutionEntity;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs rule executions after submit and evaluateFaultRules (D8), on a bounded worker pool (Q3). Each run carries a
 * token; a result whose token no longer matches (request deleted, stuck job, new submit) is discarded (D13).
 */
@Service
public class EvaluationService {

    private static final Logger LOG = LoggerFactory.getLogger(EvaluationService.class);

    private final Repositories.Requests requests;
    private final Repositories.Executions executions;
    private final Repositories.Documents documents;
    private final Repositories.DocumentContents contents;
    private final Repositories.MimeTypes mimeTypes;
    private final ValidationServiceClient validation;
    private final EidasDocuments eidas;
    private final ApprovalService approval;
    private final Transitions transitions;
    private final MailOutbox mail;
    private final TaskExecutor executor;
    private final TransactionTemplate tx;
    private final MeterRegistry meters;

    public EvaluationService(Repositories.Requests requests, Repositories.Executions executions,
                             Repositories.Documents documents, Repositories.DocumentContents contents,
                             Repositories.MimeTypes mimeTypes, ValidationServiceClient validation,
                             EidasDocuments eidas, ApprovalService approval, Transitions transitions, MailOutbox mail,
                             @Qualifier("evaluationExecutor") TaskExecutor executor, TransactionTemplate tx,
                             MeterRegistry meters) {
        this.requests = requests;
        this.executions = executions;
        this.documents = documents;
        this.contents = contents;
        this.mimeTypes = mimeTypes;
        this.validation = validation;
        this.eidas = eidas;
        this.approval = approval;
        this.transitions = transitions;
        this.mail = mail;
        this.executor = executor;
        this.tx = tx;
        this.meters = meters;
    }

    /** Marks the executions as running under a new token; the caller holds the transaction. */
    public UUID start(RequestEntity r, List<RuleExecutionEntity> toRun) {
        UUID token = UUID.randomUUID();
        Instant now = MimeTypeService.now();
        for (RuleExecutionEntity e : toRun) {
            e.setStatus(ExecutionStatus.IN_PROGRESS.name());
            e.setRunToken(token);
            e.setRemarks(null);
            e.setExecutionStart(now);
            e.setExecutionEnd(null);
            executions.save(e);
        }
        r.setEvaluationStartedAt(now);
        UUID requestId = r.getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                schedule(requestId, token);
            }
        });
        return token;
    }

    void schedule(UUID requestId, UUID token) {
        try {
            executor.execute(() -> run(requestId, token));
        } catch (RejectedExecutionException e) {
            // Queue full (Q3): the request stays EVALUATING; the stuck job moves it to IN_REVIEW with FAULT.
            meters.counter("onboarding.evaluation.rejected").increment();
            LOG.warn("evaluation queue full; request {} waits for the stuck job", requestId);
        }
    }

    void run(UUID requestId, UUID token) {
        try {
            List<RuleExecutionEntity> todo = tx.execute(s -> executions.findByRequestIdOrderByPositionAsc(requestId)
                    .stream().filter(e -> token.equals(e.getRunToken())).toList());
            for (RuleExecutionEntity e : todo) {
                Result result = evaluate(RuleSnapshot.fromJson(e.getDefinition()), requestId);
                tx.executeWithoutResult(s -> executions.findById(e.getId())
                        .filter(x -> token.equals(x.getRunToken()))
                        .ifPresent(x -> {
                            x.setStatus(result.status().name());
                            x.setRemarks(Views.remarksJson(result.remarks()));
                            x.setExecutionEnd(MimeTypeService.now());
                            x.setRunToken(null);
                            executions.save(x);
                        }));
            }
            finish(requestId);
        } catch (RuntimeException e) {
            // Store or programming failure: the stuck job recovers the request (Q7).
            LOG.error("evaluation of request {} failed: {}", requestId, e.toString());
        }
    }

    /** D8 outcome once no execution is running. */
    void finish(UUID requestId) {
        Evaluation.Outcome outcome;
        try {
            outcome = tx.execute(s -> {
                RequestEntity r = requests.findById(requestId).orElse(null);
                if (r == null || !RequestStatus.EVALUATING.name().equals(r.getStatus())) {
                    return null;
                }
                List<RuleExecutionEntity> all = executions.findByRequestIdOrderByPositionAsc(requestId);
                if (all.stream().anyMatch(e -> ExecutionStatus.IN_PROGRESS.name().equals(e.getStatus()))) {
                    return null;
                }
                List<Evaluation.Result> results = all.stream().map(e -> new Evaluation.Result(
                        ExecutionStatus.valueOf(e.getStatus()), e.getRequired(), e.getForApproval())).toList();
                Evaluation.Outcome o = Evaluation.outcome(results, !r.getIdentityAttributes().isEmpty());
                switch (o) {
                    case RETURN_FOR_CORRECTION -> {
                        transitions.move(r, RequestStatus.IN_PROGRESS, null);
                        requests.saveAndFlush(r);
                        mail.toApplicant(r, MailOutbox.ApplicantEvent.RETURNED_FOR_CORRECTION);
                    }
                    case IN_REVIEW -> {
                        transitions.move(r, RequestStatus.IN_REVIEW, null);
                        requests.saveAndFlush(r);
                        mail.readyForReview(r);
                    }
                    default -> { }
                }
                return o;
            });
        } catch (OptimisticLockingFailureException e) {
            LOG.info("request {} changed while its evaluation ended; left as is", requestId);
            return;
        }
        meters.counter("onboarding.evaluation.completed", "outcome", String.valueOf(outcome)).increment();
        if (outcome == Evaluation.Outcome.AUTO_APPROVE) {
            approval.autoApprove(requestId);
        }
    }

    /** The result of one rule. */
    record Result(ExecutionStatus status, List<RemarkDto> remarks) {
    }

    /** The document a leaf rule checks, read in a short transaction. */
    private record Doc(DocumentEntity entity, byte[] content, String mimeType) {
    }

    Result evaluate(RuleSnapshot rule, UUID requestId) {
        RuleType type = RuleType.valueOf(rule.ruleType());
        if (type == RuleType.COMPOSITE) {
            List<ExecutionStatus> statuses = new ArrayList<>();
            List<RemarkDto> remarks = new ArrayList<>();
            for (RuleSnapshot child : rule.children()) {
                Result r = evaluate(child, requestId);
                statuses.add(r.status());
                r.remarks().forEach(x -> remarks.add(x.ruleName() == null
                        ? new RemarkDto(x.code(), x.message(), child.name()) : x));
            }
            Strategy strategy = rule.strategy() == null ? Strategy.ALL : Strategy.valueOf(rule.strategy());
            return new Result(Evaluation.composite(strategy, statuses), remarks);
        }
        Doc doc = tx.execute(s -> loadDoc(rule.documentId(), requestId));
        boolean hasContent = doc != null && doc.content() != null && doc.content().length > 0;
        return switch (type) {
            case DOCUMENT_PRESENCE_CHECK -> hasContent ? ok() : rejected(rule, "DOCUMENT_MISSING",
                    "The document has no content");
            case DOCUMENT_CONTENT_CHECK -> hasContent ? content(rule, doc) : rejected(rule, "DOCUMENT_MISSING",
                    "The document has no content");
            case EIDAS -> hasContent ? eidasRule(rule, doc) : rejected(rule, "EIDAS_DOCUMENT_MISSING",
                    "No eIDAS document was fetched");
            default -> throw new IllegalStateException();
        };
    }

    private Doc loadDoc(UUID documentId, UUID requestId) {
        if (documentId == null) {
            return null;
        }
        DocumentEntity d = documents.findByIdAndRequestId(documentId, requestId).orElse(null);
        if (d == null) {
            return null;
        }
        byte[] content = contents.findById(d.getId()).map(DocumentContentEntity::getContent).orElse(null);
        String mime = mimeTypes.findById(d.getMimeTypeId()).map(MimeTypeEntity::getValue).orElse(null);
        return new Doc(d, content, mime);
    }

    private Result content(RuleSnapshot rule, Doc doc) {
        ValidationServiceClient.Answer a = validation.validate(rule.validationUri(), doc.entity().getId(),
                doc.entity().getFilename(), doc.mimeType(), doc.content());
        List<RemarkDto> remarks = a.remarks() == null ? List.of() : a.remarks().stream()
                .map(r -> new RemarkDto(r.code(), r.message(), rule.name())).toList();
        return new Result(a.status(), remarks);
    }

    /** D24 and D69: an unverified document is FAULT; a document without the attribute is REJECTED. */
    private Result eidasRule(RuleSnapshot rule, Doc doc) {
        if (!Boolean.TRUE.equals(doc.entity().getEidasVerified())) {
            return new Result(ExecutionStatus.FAULT, List.of(new RemarkDto("EIDAS_SIGNATURE_NOT_VERIFIED",
                    "The eIDAS document signature could not be verified against the trust list", rule.name())));
        }
        var parsed = eidas.parse(doc.content());
        if (parsed.isEmpty()) {
            return new Result(ExecutionStatus.FAULT, List.of(new RemarkDto("EIDAS_DOCUMENT_INVALID",
                    "The eIDAS document is not readable", rule.name())));
        }
        var attribute = ReferenceData.eidasAttribute(rule.eidasAttributeId()).orElse(null);
        if (attribute == null) {
            return rejected(rule, "EIDAS_ATTRIBUTE_UNKNOWN", "The eIDAS attribute is unknown");
        }
        if (parsed.get().personType() != null && rule.eidasPersonType() != null
                && !rule.eidasPersonType().equals(parsed.get().personType())) {
            return rejected(rule, "EIDAS_PERSON_TYPE", "The eIDAS document is of another person type");
        }
        List<String> values = parsed.get().attributes().stream()
                .filter(a -> attribute.uri().equals(a.uri())
                        || (a.uri() == null && attribute.friendlyName().equals(a.friendlyName())))
                .map(EidasDocuments.Attribute::value).toList();
        boolean match = Condition.CONTAINS.name().equals(rule.eidasCondition())
                ? values.stream().anyMatch(v -> v != null && rule.eidasValue() != null && v.contains(rule.eidasValue()))
                : values.stream().anyMatch(v -> v != null && !v.isEmpty());
        return match ? ok() : rejected(rule, "EIDAS_CONDITION_NOT_MET",
                "The eIDAS attribute " + attribute.friendlyName() + " does not meet the condition");
    }

    private static Result ok() {
        return new Result(ExecutionStatus.SUCCESS, List.of());
    }

    private static Result rejected(RuleSnapshot rule, String code, String message) {
        return new Result(ExecutionStatus.REJECTED, List.of(new RemarkDto(code, message, rule.name())));
    }
}
