package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.manager.config.ManagerProperties;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.OfferStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.store.UsageContractRepository;
import java.time.Clock;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The Consumer's accept or reject of the usage contract offer (D14, D33, D42): synchronous signing chain, then the
 * commit after the connector /signed call.
 */
@Service
public class OfferDecisionService {

    private static final Logger LOG = LoggerFactory.getLogger(OfferDecisionService.class);

    private final UsageContractRepository contracts;
    private final CredentialSteps steps;
    private final Notifications notifications;
    private final EstablishmentService establishment;
    private final org.springframework.transaction.support.TransactionTemplate tx;
    private final ManagerProperties properties;
    private final JsonMapper mapper;
    private final Clock clock;

    public OfferDecisionService(
            UsageContractRepository contracts,
            CredentialSteps steps,
            Notifications notifications,
            EstablishmentService establishment,
            org.springframework.transaction.support.TransactionTemplate tx,
            ManagerProperties properties,
            JsonMapper mapper,
            Clock clock) {
        this.contracts = contracts;
        this.steps = steps;
        this.notifications = notifications;
        this.establishment = establishment;
        this.tx = tx;
        this.properties = properties;
        this.mapper = mapper;
        this.clock = clock;
    }

    /**
     * Accepts the offer: issue, sign, store in the wallet, /signed/true, then commit FINALIZING (D14).
     *
     * @param contractNegotiationId negotiation
     */
    public void accept(String contractNegotiationId) {
        UsageContract record = startDecision(contractNegotiationId);
        try {
            JsonNode credential = steps.issueAndSign(CredentialChecks.subjectOf(record, false), Neighbour.Mode.REQUEST);
            steps.storeInWallet(credential, Neighbour.Mode.REQUEST);
            steps.signedDecision(contractNegotiationId, true);
            tx.executeWithoutResult(status -> {
                record.offerStatus = OfferStatus.ACCEPTED;
                record.processStatus = ProcessStatus.ACCEPTED;
                record.establishmentStatus = EstablishmentStatus.FINALIZING;
                record.consumerSignatureDate = clock.instant();
                record.consumerCredential = mapper.writeValueAsString(credential);
                record.decisionStartedAt = null;
                establishment.save(record);
                notifications.connector(
                        ConnectorNotification.USAGE_CONTRACT_OFFER_SIGNED,
                        contractNegotiationId,
                        Map.of("credential", credential));
            });
            LOG.atInfo()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("Usage contract offer accepted and signed");
        } catch (StepFailure e) {
            clearMarker(record);
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("Accept chain failed; nothing recorded");
            throw ApiException.internal(e.detail());
        }
    }

    /**
     * Rejects the offer: /signed/false, then commit TERMINATED (D14).
     *
     * @param contractNegotiationId negotiation
     */
    public void reject(String contractNegotiationId) {
        UsageContract record = startDecision(contractNegotiationId);
        try {
            steps.signedDecision(contractNegotiationId, false);
            tx.executeWithoutResult(status -> {
                record.offerStatus = OfferStatus.REJECTED;
                record.terminateEstablishment();
                record.decisionStartedAt = null;
                establishment.save(record);
            });
            LOG.atInfo()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("Usage contract offer rejected");
        } catch (StepFailure e) {
            clearMarker(record);
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("Reject failed; nothing recorded");
            throw ApiException.internal(e.detail());
        }
    }

    private UsageContract startDecision(String contractNegotiationId) {
        UsageContract record = contracts
                .find(contractNegotiationId)
                .orElseThrow(() -> ApiException.notFound("No usage contract offer for this contractNegotiationId"));
        if (record.side != Side.CONSUMER || record.offerStatus != OfferStatus.CREATED) {
            throw ApiException.conflict("The usage contract offer is not awaiting a decision");
        }
        if (record.decisionStartedAt != null
                && record.decisionRunning(clock.instant(), properties.acceptMarkerSeconds())) {
            throw ApiException.conflict("A decision on this offer is running");
        }
        record.decisionStartedAt = clock.instant();
        establishment.save(record);
        return record;
    }

    private void clearMarker(UsageContract record) {
        try {
            contracts.find(record.contractNegotiationId).ifPresent(current -> {
                current.decisionStartedAt = null;
                establishment.save(current);
            });
        } catch (RuntimeException e) {
            LOG.atWarn()
                    .setCause(e)
                    .addKeyValue("contractNegotiationId", record.contractNegotiationId)
                    .log("Decision marker not cleared; it expires on its own");
        }
    }
}
