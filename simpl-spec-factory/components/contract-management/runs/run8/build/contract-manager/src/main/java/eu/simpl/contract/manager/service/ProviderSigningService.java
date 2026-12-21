package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.Times;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.domain.ValidationResult;
import eu.simpl.contract.manager.store.TaskKind;
import eu.simpl.contract.manager.store.UsageContractRepository;
import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Provider signing (D18, D40, D41, D66): after a SUCCESS validation, issue and sign the Provider's usage contract VC
 * over the own record, store it in the wallet, record providerSignatureDate and keep FINALIZING.
 */
@Service
public class ProviderSigningService {

    public static final int RETRIES = 3;
    private static final Logger LOG = LoggerFactory.getLogger(ProviderSigningService.class);

    private final UsageContractRepository contracts;
    private final CredentialSteps steps;
    private final Notifications notifications;
    private final EstablishmentService establishment;
    private final TransactionTemplate tx;
    private final JsonMapper mapper;
    private final Clock clock;

    public ProviderSigningService(
            UsageContractRepository contracts,
            CredentialSteps steps,
            Notifications notifications,
            EstablishmentService establishment,
            TransactionTemplate tx,
            JsonMapper mapper,
            Clock clock) {
        this.contracts = contracts;
        this.steps = steps;
        this.notifications = notifications;
        this.establishment = establishment;
        this.tx = tx;
        this.mapper = mapper;
        this.clock = clock;
    }

    public static boolean readyToSign(UsageContract record) {
        return record.side == Side.PROVIDER
                && record.establishmentStatus == EstablishmentStatus.FINALIZING
                && record.validationResult == ValidationResult.SUCCESS
                && record.providerSignatureDate == null;
    }

    /**
     * POST .../issue (D18, D40, D53): signs synchronously.
     *
     * @param record the record found by agreement
     * @return the record after signing
     */
    public UsageContract issue(UsageContract record) {
        if (!readyToSign(record)) {
            throw ApiException.conflict("The usage contract is not waiting for the Provider signature");
        }
        try {
            return sign(record, Neighbour.Mode.REQUEST);
        } catch (StepFailure e) {
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("contractNegotiationId", record.contractNegotiationId)
                    .log("Provider signing failed; the usage contract stays FINALIZING");
            throw ApiException.internal(e.detail());
        }
    }

    /**
     * The automatic signing after a SUCCESS validation; a failure schedules the retries of D41.
     *
     * @param contractNegotiationId negotiation
     * @param attempt tries made before this one
     * @return true when signed or nothing is left to do
     */
    public boolean signAutomatically(String contractNegotiationId, int attempt) {
        UsageContract record = contracts.find(contractNegotiationId).orElse(null);
        if (record == null || !readyToSign(record)) {
            return true;
        }
        try {
            sign(record, Neighbour.Mode.BACKGROUND);
            return true;
        } catch (StepFailure e) {
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .addKeyValue("attempt", attempt + 1)
                    .addKeyValue("detail", e.detail())
                    .log("Automatic Provider signing failed; the usage contract stays FINALIZING");
            return false;
        } catch (ApiException e) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("Automatic Provider signing skipped: the usage contract changed meanwhile");
            return true;
        }
    }

    /**
     * Queues the first retry after a failed automatic signing (D41: 1 s, 2 s, 4 s).
     *
     * @param contractNegotiationId negotiation
     */
    public void scheduleRetry(String contractNegotiationId) {
        tx.executeWithoutResult(status -> notifications.task(TaskKind.PROVIDER_SIGNING, contractNegotiationId, 1));
    }

    private UsageContract sign(UsageContract record, Neighbour.Mode mode) {
        if (!consumerValuesMatch(record)) {
            markTechnicalFailure(record);
            throw new StepFailure("The Consumer's credential does not carry the values of the record", null);
        }
        JsonNode credential = steps.issueAndSign(CredentialChecks.subjectOf(record, true), mode);
        steps.storeInWallet(credential, mode);
        return tx.execute(status -> {
            UsageContract current = contracts.find(record.contractNegotiationId).orElseThrow();
            if (!readyToSign(current)) {
                throw ApiException.conflict("The usage contract changed during signing");
            }
            current.providerSignatureDate = clock.instant();
            current.providerCredential = mapper.writeValueAsString(credential);
            current.expirationDate = CredentialChecks.textOf(credential, "validUntil")
                    .flatMap(Times::parse)
                    .orElse(null);
            establishment.save(current);
            notifications.connector(
                    ConnectorNotification.USAGE_CONTRACT_SIGNED,
                    current.contractNegotiationId,
                    Map.of("credential", credential));
            LOG.atInfo()
                    .addKeyValue("contractNegotiationId", current.contractNegotiationId)
                    .log("Provider signed and stored the usage contract; waiting for the Consumer confirmation");
            return current;
        });
    }

    /** D66: the Consumer's VC must carry the record's values for the five signed fields. */
    private boolean consumerValuesMatch(UsageContract record) {
        if (record.consumerCredential == null) {
            return false;
        }
        JsonNode subject = mapper.readTree(record.consumerCredential).get("credentialSubject");
        Map<String, String> own = CredentialChecks.subjectOf(record, false);
        for (String field : CredentialChecks.SUBJECT_FIELDS) {
            if (!Objects.equals(
                    own.get(field), CredentialChecks.textOf(subject, field).orElse(null))) {
                return false;
            }
        }
        return true;
    }

    private void markTechnicalFailure(UsageContract record) {
        tx.executeWithoutResult(
                status -> contracts.find(record.contractNegotiationId).ifPresent(current -> {
                    current.validationResult = ValidationResult.FAILED;
                    current.rejectionReason = RejectionReason.TECHNICAL_VALIDATION_ERROR;
                    current.validationDetail = "Credential values differ from the record";
                    current.validatedAt = clock.instant();
                    establishment.save(current);
                }));
    }
}
