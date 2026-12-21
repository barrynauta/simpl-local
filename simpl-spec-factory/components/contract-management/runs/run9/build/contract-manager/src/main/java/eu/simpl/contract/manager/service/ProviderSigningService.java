package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.client.CallKind;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.domain.ValidationResult;
import eu.simpl.contract.manager.store.UsageContractStore;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Provider signing (D18 as changed by D40, D41, D66): after validation SUCCESS the Provider's usage
 * contract VC is issued over its own record, signed and stored; the record stays FINALIZING until the
 * Consumer confirms. POST .../issue runs it synchronously.
 */
@Service
public class ProviderSigningService {

    /** Result of an automatic signing attempt. */
    public enum Result {
        SIGNED,
        NOT_APPLICABLE,
        FAILED
    }

    static final String SUBJECT_DIFFERS = "The Consumer's credentialSubject differs from the Provider's record";

    private final UsageContractStore store;
    private final CredentialFlows flows;
    private final Outbox outbox;
    private final Json json;
    private final Clock clock;
    private final TransactionTemplate tx;

    public ProviderSigningService(
            UsageContractStore store,
            CredentialFlows flows,
            Outbox outbox,
            Json json,
            Clock clock,
            TransactionTemplate tx) {
        this.store = store;
        this.flows = flows;
        this.outbox = outbox;
        this.json = json;
        this.clock = clock;
        this.tx = tx;
    }

    /** True while a breaker of the signing chain refuses background calls (D64: not a retry). */
    public boolean signingBreakersOpen() {
        return flows.backgroundBlocked();
    }

    static boolean readyToSign(UsageContract r) {
        return r.side == Side.PROVIDER
                && r.establishmentStatus == EstablishmentStatus.FINALIZING
                && r.validationResult == ValidationResult.SUCCESS
                && r.providerSignatureDate == null;
    }

    /** The automatic signing after validation; failures are retried by the task worker (D41). */
    public Result signAutomatically(String contractNegotiationId) {
        UsageContract record = store.find(contractNegotiationId).orElse(null);
        if (record == null || !readyToSign(record)) {
            return Result.NOT_APPLICABLE;
        }
        if (!sameAsRecord(record, json.read(record.receivedVc))) {
            failValidation(contractNegotiationId);
            return Result.NOT_APPLICABLE;
        }
        try {
            sign(record, CallKind.BACKGROUND);
            return Result.SIGNED;
        } catch (StepFailure e) {
            return Result.FAILED;
        }
    }

    /** POST .../issue: 404, 409 unless ready, 500 with the step's detail, else the signed record. */
    public UsageContract issue(String contractAgreementId, String contractDefinitionId) {
        UsageContract record = store.findByAgreement(contractAgreementId)
                .orElseThrow(() -> ApiException.notFound("No usage contract for this contractAgreementId"));
        if (contractDefinitionId != null
                && record.contractDefinitionId != null
                && !record.contractDefinitionId.equals(contractDefinitionId)) {
            throw ApiException.notFound("No usage contract for this contractDefinitionId");
        }
        if (!readyToSign(record)) {
            throw ApiException.conflict("The usage contract is not ready for Provider signing");
        }
        try {
            return sign(record, CallKind.REQUEST);
        } catch (StepFailure e) {
            throw ApiException.serverError(e.getMessage());
        }
    }

    private UsageContract sign(UsageContract record, CallKind kind) {
        JsonNode credential = flows.issueAndSign(Subjects.provider(json, record), kind);
        flows.storeInWallet(credential, kind);
        return tx.execute(status -> {
            UsageContract current = store.find(record.contractNegotiationId).orElseThrow();
            if (!readyToSign(current)) {
                throw ApiException.conflict("The usage contract was signed meanwhile");
            }
            Instant now = clock.instant();
            current.providerVc = json.write(credential);
            current.providerSignatureDate = now;
            current.expirationDate = VerificationService.safeDate(credential);
            current.lastUpdatedDate = now;
            store.update(current);
            ObjectNode payload = json.object();
            payload.set("credential", credential);
            outbox.notifyConnector("USAGE_CONTRACT_SIGNED", current.contractNegotiationId, payload);
            return current;
        });
    }

    /** D66: the first five subject fields of the Consumer's VC must equal the record. */
    static boolean sameAsRecord(UsageContract r, JsonNode credential) {
        JsonNode subject = CredentialChecks.subject(credential);
        List<String[]> pairs = List.of(
                new String[] {r.contractNegotiationId, CredentialChecks.text(subject, "contractNegotiationId")},
                new String[] {r.assetId, CredentialChecks.text(subject, "assetId")},
                new String[] {r.providerId, CredentialChecks.text(subject, "providerId")},
                new String[] {r.consumerId, CredentialChecks.text(subject, "consumerId")},
                new String[] {r.offerHash, CredentialChecks.text(subject, "offerHash")});
        return subject != null && pairs.stream().allMatch(p -> p[0] != null && Objects.equals(p[0], p[1]));
    }

    private void failValidation(String contractNegotiationId) {
        tx.executeWithoutResult(status -> {
            UsageContract current = store.find(contractNegotiationId).orElseThrow();
            Instant now = clock.instant();
            current.recordValidation(
                    ValidationResult.FAILED, RejectionReason.TECHNICAL_VALIDATION_ERROR, SUBJECT_DIFFERS, now);
            current.lastUpdatedDate = now;
            store.update(current);
            ObjectNode payload = json.object();
            payload.put("rejectionReason", RejectionReason.TECHNICAL_VALIDATION_ERROR.name());
            payload.put("detail", SUBJECT_DIFFERS);
            outbox.notifyConnector("VALIDATION_FAILED", contractNegotiationId, payload);
        });
    }
}
