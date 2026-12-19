package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.NeighbourException;
import eu.simpl.contract.manager.client.ConnectorNotifier;
import eu.simpl.contract.manager.client.EmailNotifier;
import eu.simpl.contract.manager.client.SigningClient;
import eu.simpl.contract.manager.config.CmProperties;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.domain.ValidationResult;
import eu.simpl.contract.manager.domain.Vc;
import eu.simpl.contract.manager.persistence.UsageContractRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** Validation of a received usage contract VC (D16, D17, D19, D20, D40, D41, D47): synchronous intake, async checks. */
@Service
public class ValidationService {

    /** The outcome of the checks: SUCCESS, REJECTED with a reason, or FAILED with a detail. */
    record Outcome(ValidationResult result, RejectionReason reason, String detail) {}

    private static final Logger LOG = LoggerFactory.getLogger(ValidationService.class);

    private final UsageContractRepository repository;
    private final SigningClient signing;
    private final ConnectorNotifier notifier;
    private final EmailNotifier email;
    private final ProviderSigningService providerSigning;
    private final TaskExecutor executor;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final Set<String> trustedIssuers;
    private final MeterRegistry meters;

    public ValidationService(
            UsageContractRepository repository,
            SigningClient signing,
            ConnectorNotifier notifier,
            EmailNotifier email,
            ProviderSigningService providerSigning,
            TaskExecutor applicationTaskExecutor,
            TransactionTemplate tx,
            ObjectMapper mapper,
            Clock clock,
            CmProperties props,
            MeterRegistry meters) {
        this.repository = repository;
        this.signing = signing;
        this.notifier = notifier;
        this.email = email;
        this.providerSigning = providerSigning;
        this.executor = applicationTaskExecutor;
        this.tx = tx;
        this.mapper = mapper;
        this.clock = clock;
        this.trustedIssuers = Set.copyOf(props.trustedIssuers());
        this.meters = meters;
        for (ValidationResult result : ValidationResult.values()) {
            meters.counter("contract_validation_results", "result", result.name());
        }
    }

    Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    /** PUT /verifications/{id}: records PENDING and starts the asynchronous validation (D16). */
    public void start(String negotiationId, ObjectNode credential) {
        UsageContract record =
                repository.find(negotiationId).orElseThrow(() -> ApiException.notFound("Usage contract"));
        if (!record.acceptsVerification()) {
            throw duplicate(negotiationId);
        }
        record.validationStarted(mapper.writeValueAsString(credential), now());
        if (!repository.update(record)) {
            throw duplicate(negotiationId);
        }
        meters.counter("contract_validation_results", "result", ValidationResult.PENDING.name())
                .increment();
        executor.execute(() -> validateSafely(negotiationId));
    }

    private static ApiException duplicate(String negotiationId) {
        LOG.atWarn()
                .addKeyValue("contractNegotiationId", negotiationId)
                .addKeyValue("reason", "DUPLICATE_OR_REPLAYED_SUBMISSION")
                .log("Verification refused: DUPLICATE_OR_REPLAYED_SUBMISSION");
        return ApiException.conflict("A validation is running or a final result exists for this usage contract");
    }

    void validateSafely(String negotiationId) {
        try {
            validate(negotiationId);
        } catch (RuntimeException e) {
            LOG.atError()
                    .addKeyValue("contractNegotiationId", negotiationId)
                    .setCause(e)
                    .log("Validation stopped by a technical error");
            try {
                apply(negotiationId, null, failed("A technical error stopped the validation"));
            } catch (RuntimeException again) {
                LOG.atError()
                        .addKeyValue("contractNegotiationId", negotiationId)
                        .log("Validation result FAILED could not be stored");
            }
        }
    }

    void validate(String negotiationId) {
        UsageContract record = repository.find(negotiationId).orElse(null);
        if (record == null || record.getValidationResult() != ValidationResult.PENDING) {
            return;
        }
        String received = record.isProvider() ? record.getConsumerCredential() : record.getProviderCredential();
        ObjectNode credential = Vc.parse(received);
        Outcome outcome = credential == null
                ? new Outcome(ValidationResult.REJECTED, RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE, null)
                : evaluate(record, credential);
        if (outcome.result() == ValidationResult.SUCCESS && !record.isProvider()) {
            outcome = storeConsumerCopy(credential);
        }
        meters.counter("contract_validation_results", "result", outcome.result().name())
                .increment();
        apply(negotiationId, credential, outcome);
    }

    Outcome evaluate(UsageContract record, ObjectNode credential) {
        Optional<RejectionReason> local = CredentialChecks.check(record, credential, clock.instant(), trustedIssuers);
        if (local.isPresent()) {
            return rejected(local.get());
        }
        try {
            String id = CredentialChecks.credentialId(credential);
            if (id == null || !"ACTIVE".equals(signing.credentialStatus(id))) {
                return rejected(RejectionReason.trustIssue(record.getSide()));
            }
            String signature = signing.verify(credential);
            if ("INVALID".equals(signature)) {
                return rejected(RejectionReason.invalidSignature(record.getSide()));
            }
            if (!"VALID".equals(signature)) {
                return failed("The Signer Service could not decide on the signature");
            }
            if (record.isProvider()
                    && repository.otherActiveOrSigned(
                            record.getConsumerId(), record.getAssetId(), record.getContractNegotiationId())) {
                return rejected(RejectionReason.EXISTING_USAGE_CONTRACT);
            }
        } catch (NeighbourException e) {
            return failed("A dependency of the validation did not answer");
        }
        return new Outcome(ValidationResult.SUCCESS, null, null);
    }

    /** Consumer side: the signed usage contract is stored in the Consumer wallet before FINALIZED (D10c, D19). */
    Outcome storeConsumerCopy(ObjectNode credential) {
        try {
            signing.store(credential);
            return new Outcome(ValidationResult.SUCCESS, null, null);
        } catch (NeighbourException e) {
            return failed(e.getMessage());
        }
    }

    void apply(String negotiationId, ObjectNode credential, Outcome outcome) {
        UsageContract saved = tx.execute(status -> {
            UsageContract record = repository.find(negotiationId).orElse(null);
            if (record == null || record.getValidationResult() != ValidationResult.PENDING) {
                return null;
            }
            change(record, credential, outcome);
            if (!repository.update(record)) {
                return null;
            }
            notifyConnector(record, outcome);
            return record;
        });
        if (saved == null) {
            LOG.atWarn().addKeyValue("contractNegotiationId", negotiationId).log("Validation result not applied");
            return;
        }
        if (outcome.result() == ValidationResult.REJECTED && saved.isProvider()) {
            email.validationRejected(
                    negotiationId, saved.getConsumerId(), outcome.reason().name());
        }
        if (outcome.result() == ValidationResult.SUCCESS && saved.isProvider()) {
            providerSigning.signWithRetries(negotiationId);
        }
    }

    void change(UsageContract record, ObjectNode credential, Outcome outcome) {
        switch (outcome.result()) {
            case REJECTED -> record.validationRejected(outcome.reason(), now());
            case FAILED -> record.validationFailed(outcome.detail(), now());
            default -> {
                if (record.isProvider()) {
                    record.providerValidationSucceeded(now());
                } else {
                    record.consumerConfirmed(CredentialChecks.date(credential, "validUntil"), now());
                }
            }
        }
    }

    void notifyConnector(UsageContract record, Outcome outcome) {
        String id = record.getContractNegotiationId();
        switch (outcome.result()) {
            case REJECTED ->
                notifier.notifyAfterCommit(
                        id,
                        "NEGOTIATION_TERMINATED",
                        mapper.createObjectNode()
                                .put("rejectionReason", outcome.reason().name()));
            case FAILED ->
                notifier.notifyAfterCommit(
                        id,
                        "VALIDATION_FAILED",
                        mapper.createObjectNode()
                                .put("rejectionReason", RejectionReason.TECHNICAL_VALIDATION_ERROR.name())
                                .put("detail", outcome.detail()));
            default -> {
                if (!record.isProvider()) {
                    notifier.notifyAfterCommit(
                            id,
                            "USAGE_CONTRACT_CONFIRMED",
                            mapper.createObjectNode().put("contractAgreementId", record.getContractAgreementId()));
                }
            }
        }
    }

    private static Outcome rejected(RejectionReason reason) {
        return new Outcome(ValidationResult.REJECTED, reason, null);
    }

    private static Outcome failed(String detail) {
        return new Outcome(ValidationResult.FAILED, RejectionReason.TECHNICAL_VALIDATION_ERROR, detail);
    }
}
