package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.client.CallKind;
import eu.simpl.contract.common.client.NeighbourException;
import eu.simpl.contract.common.client.NeighbourResponse;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.config.ManagerSettings;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.TaskType;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.domain.ValidationResult;
import eu.simpl.contract.manager.store.UsageContractStore;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Validation of a received usage contract VC (D16, D17, D19, D20, D41, D47): synchronous acceptance of
 * the submission, then the asynchronous checks in their fixed order and their effects.
 */
@Service
public class VerificationService {

    static final String DETAIL_DEPENDENCY = "A service needed for the validation did not answer";
    static final String DETAIL_INDETERMINATE = "The Signer Service could not decide on the signature";
    private static final Logger LOG = LoggerFactory.getLogger(VerificationService.class);

    private final UsageContractStore store;
    private final Neighbours neighbours;
    private final CredentialFlows flows;
    private final Outbox outbox;
    private final Json json;
    private final Clock clock;
    private final TransactionTemplate tx;
    private final ManagerSettings settings;
    private final ManagerMetrics metrics;

    public VerificationService(
            UsageContractStore store,
            Neighbours neighbours,
            CredentialFlows flows,
            Outbox outbox,
            Json json,
            Clock clock,
            TransactionTemplate tx,
            ManagerSettings settings,
            ManagerMetrics metrics) {
        this.store = store;
        this.neighbours = neighbours;
        this.flows = flows;
        this.outbox = outbox;
        this.json = json;
        this.clock = clock;
        this.tx = tx;
        this.settings = settings;
        this.metrics = metrics;
    }

    /** The outcome of one validation. */
    public record Outcome(ValidationResult result, RejectionReason reason, String detail) {

        static Outcome success() {
            return new Outcome(ValidationResult.SUCCESS, null, null);
        }

        static Outcome rejected(RejectionReason reason) {
            return new Outcome(ValidationResult.REJECTED, reason, null);
        }

        static Outcome failed(String detail) {
            return new Outcome(ValidationResult.FAILED, RejectionReason.TECHNICAL_VALIDATION_ERROR, detail);
        }
    }

    /** PUT /verifications: 404, 409 for a duplicate or replay, else PENDING and the async run. */
    public void submit(String contractNegotiationId, JsonNode credential) {
        tx.executeWithoutResult(status -> {
            UsageContract record = store.find(contractNegotiationId)
                    .orElseThrow(() -> ApiException.notFound(EstablishmentService.NOT_FOUND));
            if (!expectsSubmission(record)) {
                LOG.atWarn()
                        .addKeyValue("contractNegotiationId", contractNegotiationId)
                        .addKeyValue("reason", "DUPLICATE_OR_REPLAYED_SUBMISSION")
                        .log("validation submission refused");
                throw ApiException.conflict("DUPLICATE_OR_REPLAYED_SUBMISSION: no validation can start in this state");
            }
            Instant now = clock.instant();
            record.receivedVc = json.write(credential);
            record.recordValidation(ValidationResult.PENDING, null, null, now);
            if (record.side == Side.PROVIDER) {
                record.establish(EstablishmentStatus.FINALIZING);
            }
            record.lastUpdatedDate = now;
            store.update(record);
            outbox.add(TaskType.VALIDATION, contractNegotiationId);
        });
        metrics.validation(ValidationResult.PENDING);
    }

    static boolean expectsSubmission(UsageContract r) {
        boolean openResult = r.validationResult == null || r.validationResult == ValidationResult.FAILED;
        if (r.side == Side.PROVIDER) {
            return (r.establishmentStatus == EstablishmentStatus.CREATED && r.validationResult == null)
                    || (r.establishmentStatus == EstablishmentStatus.FINALIZING
                            && r.validationResult == ValidationResult.FAILED
                            && r.providerSignatureDate == null);
        }
        return r.establishmentStatus == EstablishmentStatus.FINALIZING && openResult;
    }

    /** The asynchronous validation, run by the task worker. */
    public void run(String contractNegotiationId) {
        Optional<UsageContract> found = store.find(contractNegotiationId);
        if (found.isEmpty() || found.get().validationResult != ValidationResult.PENDING) {
            return;
        }
        UsageContract record = found.get();
        JsonNode credential = json.read(record.receivedVc);
        Outcome outcome = evaluate(record, credential);
        if (outcome.result() == ValidationResult.SUCCESS && record.side == Side.CONSUMER) {
            try {
                flows.storeInWallet(credential, CallKind.BACKGROUND);
            } catch (StepFailure e) {
                outcome = Outcome.failed(e.getMessage());
            }
        }
        commit(contractNegotiationId, outcome, credential);
    }

    Outcome evaluate(UsageContract record, JsonNode credential) {
        JsonNode own = record.side == Side.CONSUMER ? json.read(record.consumerVc) : null;
        Optional<RejectionReason> data = CredentialChecks.check(record, credential, own, clock.instant());
        if (data.isPresent()) {
            return Outcome.rejected(data.get());
        }
        Outcome trust = checkTrust(record.side, credential);
        if (trust != null) {
            return trust;
        }
        Outcome signature = checkSignature(record.side, credential);
        if (signature != null) {
            return signature;
        }
        if (record.side == Side.PROVIDER
                && store.existsBlocking(record.consumerId, record.assetId, record.contractNegotiationId)) {
            return Outcome.rejected(RejectionReason.EXISTING_USAGE_CONTRACT);
        }
        return Outcome.success();
    }

    private Outcome checkTrust(Side side, JsonNode credential) {
        String issuer = CredentialChecks.issuer(credential);
        String id = CredentialChecks.text(credential, "id");
        if (issuer == null || !settings.trustedIssuers().contains(issuer) || id == null) {
            return Outcome.rejected(RejectionReason.trustIssue(side));
        }
        NeighbourResponse response;
        try {
            response = neighbours
                    .vcIssuer()
                    .call(CallKind.BACKGROUND, HttpMethod.GET, "/credentials/status?id={id}", null, id);
        } catch (NeighbourException e) {
            return Outcome.failed(DETAIL_DEPENDENCY);
        }
        if (response.status() == 404) {
            return Outcome.rejected(RejectionReason.trustIssue(side));
        }
        JsonNode body = response.is2xx() ? json.read(response.body()) : null;
        if (body == null) {
            return Outcome.failed(DETAIL_DEPENDENCY);
        }
        return "ACTIVE".equals(CredentialChecks.text(body, "status"))
                ? null
                : Outcome.rejected(RejectionReason.trustIssue(side));
    }

    private Outcome checkSignature(Side side, JsonNode credential) {
        NeighbourResponse response;
        try {
            response = neighbours
                    .signer()
                    .call(CallKind.BACKGROUND, HttpMethod.POST, "/signatures/validation", json.write(credential));
        } catch (NeighbourException e) {
            return Outcome.failed(DETAIL_DEPENDENCY);
        }
        JsonNode body = response.is2xx() ? json.read(response.body()) : null;
        String result = CredentialChecks.text(body, "result");
        if ("VALID".equals(result)) {
            return null;
        }
        if ("INVALID".equals(result)) {
            return Outcome.rejected(RejectionReason.invalidSignature(side));
        }
        return Outcome.failed(body == null ? DETAIL_DEPENDENCY : DETAIL_INDETERMINATE);
    }

    void commit(String contractNegotiationId, Outcome outcome, JsonNode credential) {
        tx.executeWithoutResult(status -> {
            UsageContract record = store.find(contractNegotiationId).orElseThrow();
            if (record.validationResult != ValidationResult.PENDING) {
                return;
            }
            Instant now = clock.instant();
            record.recordValidation(outcome.result(), outcome.reason(), outcome.detail(), now);
            record.lastUpdatedDate = now;
            switch (outcome.result()) {
                case SUCCESS -> success(record, credential);
                case REJECTED -> rejected(record);
                default -> failed(record);
            }
            store.update(record);
        });
        metrics.validation(outcome.result());
    }

    private void success(UsageContract record, JsonNode credential) {
        if (record.side == Side.PROVIDER) {
            outbox.add(TaskType.PROVIDER_SIGNING, record.contractNegotiationId);
            return;
        }
        record.providerVc = json.write(credential);
        record.expirationDate = safeDate(credential);
        String agreementId = CredentialChecks.text(CredentialChecks.subject(credential), "contractAgreementId");
        if (record.contractAgreementId == null
                && agreementId != null
                && eu.simpl.contract.common.text.Patterns.matches(
                        eu.simpl.contract.common.text.Patterns.UUID, agreementId)
                && store.findByAgreement(agreementId).isEmpty()) {
            record.contractAgreementId = agreementId.toLowerCase(java.util.Locale.ROOT);
        }
        record.establish(EstablishmentStatus.FINALIZED);
        ObjectNode payload = json.object();
        payload.put(
                "contractAgreementId", record.contractAgreementId != null ? record.contractAgreementId : agreementId);
        outbox.notifyConnector("USAGE_CONTRACT_CONFIRMED", record.contractNegotiationId, payload);
    }

    private void rejected(UsageContract record) {
        record.establish(EstablishmentStatus.TERMINATED);
        ObjectNode payload = json.object();
        payload.put("rejectionReason", record.rejectionReason.name());
        outbox.notifyConnector("NEGOTIATION_TERMINATED", record.contractNegotiationId, payload);
        if (record.side == Side.PROVIDER) {
            outbox.add(TaskType.EMAIL, record.contractNegotiationId);
        }
    }

    private void failed(UsageContract record) {
        ObjectNode payload = json.object();
        payload.put("rejectionReason", RejectionReason.TECHNICAL_VALIDATION_ERROR.name());
        payload.put("detail", record.validationDetail);
        outbox.notifyConnector("VALIDATION_FAILED", record.contractNegotiationId, payload);
    }

    static Instant safeDate(JsonNode credential) {
        try {
            return CredentialChecks.date(credential, "validUntil");
        } catch (RuntimeException e) {
            return null;
        }
    }
}
