package eu.simpl.onboarding.service;

import eu.simpl.onboarding.client.Clients;
import eu.simpl.onboarding.domain.DocumentContentRepository;
import eu.simpl.onboarding.domain.EidasDocumentRepository;
import eu.simpl.onboarding.domain.ExecutionStatus;
import eu.simpl.onboarding.domain.OnboardingRequest;
import eu.simpl.onboarding.domain.OnboardingRequestRepository;
import eu.simpl.onboarding.domain.RequestDocument;
import eu.simpl.onboarding.domain.RequestDocumentRepository;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.domain.RuleExecution;
import eu.simpl.onboarding.domain.RuleExecutionRepository;
import eu.simpl.onboarding.error.ApiException;
import eu.simpl.onboarding.logging.TraceContext;
import eu.simpl.onboarding.web.Dtos.RemarkDto;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * The rule evaluation engine (D8). Runs after the submit is committed, on the worker pool: marks the
 * executions IN_PROGRESS, evaluates them outside any transaction (the validation call may take 10 s), then
 * stores the results and moves the request: required REJECTED -> IN_PROGRESS; FAULT -> IN_REVIEW; all
 * SUCCESS with a forApproval rule -> automatic approval; otherwise IN_REVIEW.
 */
@Service
public class EvaluationService {

    private static final Logger LOG = LoggerFactory.getLogger(EvaluationService.class);

    private final OnboardingRequestRepository requests;
    private final RequestDocumentRepository documents;
    private final DocumentContentRepository contents;
    private final EidasDocumentRepository eidasDocuments;
    private final RuleExecutionRepository executions;
    private final Clients clients;
    private final Mapper mapper;
    private final Mails mails;
    private final JsonMapper json;
    private final RequestService requestService;
    private final TransactionTemplate tx;
    private final Executor executor;

    public EvaluationService(OnboardingRequestRepository requests, RequestDocumentRepository documents,
                             DocumentContentRepository contents, EidasDocumentRepository eidasDocuments,
                             RuleExecutionRepository executions, Clients clients, Mapper mapper, Mails mails,
                             JsonMapper json, @Lazy RequestService requestService, PlatformTransactionManager tm,
                             @Qualifier("workerExecutor") Executor executor) {
        this.requests = requests;
        this.documents = documents;
        this.contents = contents;
        this.eidasDocuments = eidasDocuments;
        this.executions = executions;
        this.clients = clients;
        this.mapper = mapper;
        this.mails = mails;
        this.json = json;
        this.requestService = requestService;
        this.tx = new TransactionTemplate(tm);
        this.executor = executor;
    }

    /** Starts the evaluation once the current transaction has committed. */
    public void afterCommit(UUID requestId, boolean faultsOnly) {
        Runnable task = TraceContext.wrap(() -> run(requestId, faultsOnly));
        Runnable safe = () -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                LOG.atError().addKeyValue("onboardingRequestId", requestId)
                        .addKeyValue("reason", e.getClass().getSimpleName()).setCause(e)
                        .log("Evaluation failed; the stuck-evaluation job will finish it");
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executor.execute(safe);
                }
            });
        } else {
            executor.execute(safe);
        }
    }

    /** One leaf or composite job prepared inside the first transaction. */
    private record Job(UUID executionId, RuleDef rule, long fingerprint) {
    }

    /** What the evaluation needs about the documents, loaded once. */
    private record Docs(Map<UUID, RequestDocument> byTemplate, Map<UUID, byte[]> content,
                        Map<UUID, List<Clients.EidasValue>> eidas) {
    }

    private record Result(ExecutionStatus status, List<RemarkDto> remarks) {
    }

    void run(UUID requestId, boolean faultsOnly) {
        List<Job> jobs = new ArrayList<>();
        Docs docs = tx.execute(s -> prepare(requestId, faultsOnly, jobs));
        if (docs == null) {
            return;
        }
        Map<UUID, Result> results = new HashMap<>();
        for (Job j : jobs) {
            results.put(j.executionId(), evaluate(j.rule(), docs));
        }
        tx.executeWithoutResult(s -> finish(requestId, jobs, results));
    }

    private Docs prepare(UUID requestId, boolean faultsOnly, List<Job> jobs) {
        OnboardingRequest r = requests.findById(requestId).orElse(null);
        if (r == null || r.status != RequestStatus.EVALUATING) {
            return null;
        }
        List<RequestDocument> docList = documents.findByRequestIdOrderByPosition(requestId);
        Map<UUID, RequestDocument> byTemplate = new HashMap<>();
        for (RequestDocument d : docList) {
            if (d.documentTemplateId != null) {
                byTemplate.put(d.documentTemplateId, d);
            }
        }
        Instant now = Instant.now();
        for (RuleExecution x : executions.findByRequestIdOrderByPosition(requestId)) {
            RuleDef rule = json.readValue(x.ruleSnapshot, RuleDef.class);
            long fingerprint = fingerprint(rule, byTemplate);
            boolean changed = x.executedContentVersion == null || x.executedContentVersion != fingerprint;
            boolean run = faultsOnly ? x.status == ExecutionStatus.FAULT
                    : switch (x.status) {
                        case NOT_EXECUTED, FAULT, IN_PROGRESS -> true;
                        case REJECTED, SUCCESS -> changed;
                    };
            if (run) {
                x.status = ExecutionStatus.IN_PROGRESS;
                x.executionStart = now;
                x.executionEnd = null;
                jobs.add(new Job(x.id, rule, fingerprint));
            }
        }
        Map<UUID, byte[]> content = new HashMap<>();
        Map<UUID, List<Clients.EidasValue>> eidas = new HashMap<>();
        for (RequestDocument d : docList) {
            if (d.hasContent()) {
                contents.findById(d.id).ifPresent(c -> content.put(d.id, c.content));
                eidasDocuments.findById(d.id).ifPresent(e -> eidas.put(d.id, requestService.attributes(e.attributes)));
            }
        }
        return new Docs(byTemplate, content, eidas);
    }

    /** Sum of the content versions of the documents a rule tree refers to; versions only go up. */
    private static long fingerprint(RuleDef rule, Map<UUID, RequestDocument> byTemplate) {
        List<UUID> ids = new ArrayList<>();
        rule.collectDocumentTemplates(ids);
        long sum = 0;
        for (UUID id : ids) {
            RequestDocument d = byTemplate.get(id);
            if (d != null) {
                sum += d.contentVersion;
            }
        }
        return sum;
    }

    private Result evaluate(RuleDef rule, Docs docs) {
        try {
            return switch (rule.ruleType()) {
                case RuleDef.PRESENCE -> presence(rule, docs);
                case RuleDef.CONTENT -> content(rule, docs);
                case RuleDef.EIDAS -> eidas(rule, docs);
                case RuleDef.COMPOSITE -> composite(rule, docs);
                default -> fault(rule, "Unknown rule type");
            };
        } catch (RuntimeException e) {
            return fault(rule, "The rule could not be evaluated");
        }
    }

    private static Result fault(RuleDef rule, String message) {
        return new Result(ExecutionStatus.FAULT, List.of(new RemarkDto("RULE_FAULT", message, rule.name())));
    }

    private static Result rejected(RuleDef rule, String code, String message) {
        return new Result(ExecutionStatus.REJECTED, List.of(new RemarkDto(code, message, rule.name())));
    }

    private static final Result SUCCESS = new Result(ExecutionStatus.SUCCESS, List.of());

    private Result presence(RuleDef rule, Docs docs) {
        RequestDocument d = docs.byTemplate().get(rule.documentTemplateId());
        if (d == null) {
            return fault(rule, "The document of the rule is not part of the request");
        }
        return d.hasContent() ? SUCCESS : rejected(rule, "DOCUMENT_MISSING", "The document " + d.name + " is missing");
    }

    private Result content(RuleDef rule, Docs docs) {
        RequestDocument d = docs.byTemplate().get(rule.documentTemplateId());
        if (d == null) {
            return fault(rule, "The document of the rule is not part of the request");
        }
        byte[] bytes = docs.content().get(d.id);
        if (!d.hasContent() || bytes == null) {
            return rejected(rule, "DOCUMENT_MISSING", "The document " + d.name + " is missing");
        }
        Clients.ValidationOutcome out = clients.validate(rule.validationUri(), d.filename, bytes);
        List<RemarkDto> remarks = out.remarks().stream()
                .map(r -> new RemarkDto(r.code(), r.message(), rule.name())).toList();
        return new Result(ExecutionStatus.valueOf(out.status()), remarks);
    }

    private Result eidas(RuleDef rule, Docs docs) {
        RequestDocument d = docs.byTemplate().get(rule.documentTemplateId());
        if (d == null) {
            return fault(rule, "The document of the rule is not part of the request");
        }
        List<Clients.EidasValue> values = docs.eidas().get(d.id);
        if (values == null) {
            return rejected(rule, "EIDAS_ATTRIBUTES_MISSING", "The eIDAS attributes have not been fetched");
        }
        EidasCatalogue.Entry entry = EidasCatalogue.byId(rule.eidasAttributeId()).orElse(null);
        if (entry == null) {
            return fault(rule, "Unknown eIDAS attribute");
        }
        String value = values.stream()
                .filter(v -> matches(entry, v))
                .map(Clients.EidasValue::value).filter(Objects::nonNull).findFirst().orElse(null);
        boolean present = value != null && !value.isBlank();
        if ("CONTAINS".equals(rule.eidasAttributeCondition())) {
            String wanted = rule.eidasAttributeValue() == null ? "" : rule.eidasAttributeValue();
            return present && value.contains(wanted) ? SUCCESS
                    : rejected(rule, "EIDAS_CONDITION_NOT_MET",
                    "The eIDAS attribute " + entry.friendlyName() + " does not contain the expected value");
        }
        return present ? SUCCESS : rejected(rule, "EIDAS_ATTRIBUTE_MISSING",
                "The eIDAS attribute " + entry.friendlyName() + " is not present");
    }

    private static boolean matches(EidasCatalogue.Entry entry, Clients.EidasValue v) {
        if (v.uri() != null && EidasCatalogue.byName(v.uri()).map(e -> e.id().equals(entry.id())).orElse(false)) {
            return true;
        }
        return v.friendlyName() != null && v.friendlyName().equalsIgnoreCase(entry.friendlyName());
    }

    /** D8 composite precedence: ALL REJECTED > FAULT > SUCCESS; AT_LEAST_ONE SUCCESS > REJECTED > FAULT. */
    private Result composite(RuleDef rule, Docs docs) {
        List<Result> kids = new ArrayList<>();
        Instant now = Instant.now();
        for (RuleDef c : rule.children()) {
            if (Boolean.FALSE.equals(c.active()) || !c.isActiveAt(now)) {
                continue;
            }
            kids.add(evaluate(c, docs));
        }
        if (kids.isEmpty()) {
            return SUCCESS;
        }
        List<RemarkDto> remarks = kids.stream().flatMap(k -> k.remarks().stream()).toList();
        boolean anySuccess = kids.stream().anyMatch(k -> k.status() == ExecutionStatus.SUCCESS);
        boolean anyRejected = kids.stream().anyMatch(k -> k.status() == ExecutionStatus.REJECTED);
        boolean anyFault = kids.stream().anyMatch(k -> k.status() == ExecutionStatus.FAULT);
        ExecutionStatus status;
        if ("AT_LEAST_ONE".equals(rule.strategy())) {
            status = anySuccess ? ExecutionStatus.SUCCESS : anyRejected ? ExecutionStatus.REJECTED : ExecutionStatus.FAULT;
        } else {
            status = anyRejected ? ExecutionStatus.REJECTED : anyFault ? ExecutionStatus.FAULT : ExecutionStatus.SUCCESS;
        }
        return new Result(status, status == ExecutionStatus.SUCCESS ? List.of() : remarks);
    }

    private void finish(UUID requestId, List<Job> jobs, Map<UUID, Result> results) {
        OnboardingRequest r = requests.findById(requestId).orElse(null);
        if (r == null || r.status != RequestStatus.EVALUATING) {
            return;
        }
        Instant now = Instant.now();
        Map<UUID, Job> byId = new HashMap<>();
        jobs.forEach(j -> byId.put(j.executionId(), j));
        List<RuleExecution> all = executions.findByRequestIdOrderByPosition(requestId);
        for (RuleExecution x : all) {
            Result res = results.get(x.id);
            if (res != null) {
                x.status = res.status();
                x.remarks = mapper.remarksJson(res.remarks());
                x.executionEnd = now;
                x.executedContentVersion = byId.get(x.id).fingerprint();
            }
        }
        decide(r, all);
    }

    /** Applies the outcome order of D8 to a request in EVALUATING. */
    void decide(OnboardingRequest r, List<RuleExecution> all) {
        boolean requiredRejected = all.stream().anyMatch(x -> x.requiredRule && x.status == ExecutionStatus.REJECTED);
        boolean anyFault = all.stream().anyMatch(x -> x.status == ExecutionStatus.FAULT
                || x.status == ExecutionStatus.IN_PROGRESS || x.status == ExecutionStatus.NOT_EXECUTED);
        boolean allSuccess = !all.isEmpty() && all.stream().allMatch(x -> x.status == ExecutionStatus.SUCCESS);
        boolean forApproval = all.stream().anyMatch(x -> x.forApproval);
        if (requiredRejected) {
            requestService.changeStatus(r, RequestStatus.IN_PROGRESS, null);
        } else if (anyFault) {
            requestService.changeStatus(r, RequestStatus.IN_REVIEW, null);
        } else if (allSuccess && forApproval) {
            try {
                requestService.approveNow(r, null);
                mails.notaries(r, RequestStatus.APPROVED);
            } catch (ApiException e) {
                LOG.atWarn().addKeyValue("onboardingRequestId", r.id).addKeyValue("status", e.status().value())
                        .log("Automatic approval failed; the request goes to review");
                requestService.changeStatus(r, RequestStatus.IN_REVIEW, null);
            }
        } else {
            requestService.changeStatus(r, RequestStatus.IN_REVIEW, null);
        }
    }

    /** Finishes an evaluation that did not end in time (restart, crash): open executions become FAULT. */
    public void recover(UUID requestId) {
        tx.executeWithoutResult(s -> {
            OnboardingRequest r = requests.findById(requestId).orElse(null);
            if (r == null || r.status != RequestStatus.EVALUATING) {
                return;
            }
            Instant now = Instant.now();
            List<RuleExecution> all = executions.findByRequestIdOrderByPosition(requestId);
            for (RuleExecution x : all) {
                if (x.status == ExecutionStatus.IN_PROGRESS) {
                    x.status = ExecutionStatus.FAULT;
                    x.remarks = mapper.remarksJson(List.of(new RemarkDto("RULE_TIMEOUT",
                            "The rule evaluation did not finish in time", x.name)));
                    x.executionEnd = now;
                }
            }
            boolean pending = all.stream().anyMatch(x -> x.status == ExecutionStatus.NOT_EXECUTED);
            if (pending) {
                afterCommit(requestId, false);
                return;
            }
            decide(r, all);
        });
    }
}
