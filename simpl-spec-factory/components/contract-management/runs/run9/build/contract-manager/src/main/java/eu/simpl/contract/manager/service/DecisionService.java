package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.client.CallKind;
import eu.simpl.contract.common.client.NeighbourException;
import eu.simpl.contract.common.client.NeighbourResponse;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.config.ManagerSettings;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.OfferStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.store.UsageContractStore;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The Consumer's offer decision on the Contract Manager (D14, D33, D42): accept runs issue, sign,
 * wallet store and connector /signed/true synchronously and commits only after all succeed; reject
 * calls /signed/false and terminates.
 */
@Service
public class DecisionService {

    private static final Logger LOG = LoggerFactory.getLogger(DecisionService.class);

    private final UsageContractStore store;
    private final CredentialFlows flows;
    private final Neighbours neighbours;
    private final Outbox outbox;
    private final Json json;
    private final Clock clock;
    private final TransactionTemplate tx;
    private final ManagerSettings settings;

    public DecisionService(
            UsageContractStore store,
            CredentialFlows flows,
            Neighbours neighbours,
            Outbox outbox,
            Json json,
            Clock clock,
            TransactionTemplate tx,
            ManagerSettings settings) {
        this.store = store;
        this.flows = flows;
        this.neighbours = neighbours;
        this.outbox = outbox;
        this.json = json;
        this.clock = clock;
        this.tx = tx;
        this.settings = settings;
    }

    public void accept(String contractNegotiationId) {
        UsageContract record = startDecision(contractNegotiationId);
        JsonNode credential;
        try {
            credential = flows.issueAndSign(Subjects.consumer(json, record), CallKind.REQUEST);
            flows.storeInWallet(credential, CallKind.REQUEST);
            callSigned(contractNegotiationId, true);
        } catch (StepFailure e) {
            clearMarker(contractNegotiationId);
            LOG.atError()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .setCause(e.getCause())
                    .log("accept failed before its commit point: " + e.getMessage());
            throw ApiException.serverError(e.getMessage());
        }
        tx.executeWithoutResult(status -> {
            UsageContract current = store.find(contractNegotiationId).orElseThrow();
            Instant now = clock.instant();
            current.offerStatus = OfferStatus.ACCEPTED;
            current.establish(EstablishmentStatus.FINALIZING);
            current.processStatus = ProcessStatus.ACCEPTED;
            current.consumerSignatureDate = now;
            current.consumerVc = json.write(credential);
            current.decisionStartedAt = null;
            current.lastUpdatedDate = now;
            store.update(current);
            ObjectNode payload = json.object();
            payload.set("credential", credential);
            outbox.notifyConnector("USAGE_CONTRACT_OFFER_SIGNED", contractNegotiationId, payload);
        });
    }

    public void reject(String contractNegotiationId) {
        startDecision(contractNegotiationId);
        try {
            callSigned(contractNegotiationId, false);
        } catch (StepFailure e) {
            clearMarker(contractNegotiationId);
            throw ApiException.serverError(e.getMessage());
        }
        tx.executeWithoutResult(status -> {
            UsageContract current = store.find(contractNegotiationId).orElseThrow();
            current.offerStatus = OfferStatus.REJECTED;
            current.establish(EstablishmentStatus.TERMINATED);
            current.decisionStartedAt = null;
            current.lastUpdatedDate = clock.instant();
            store.update(current);
        });
    }

    /** Checks 404 and 409 and sets the marker of D42 in its own short transaction. */
    UsageContract startDecision(String contractNegotiationId) {
        return tx.execute(status -> {
            UsageContract record = store.find(contractNegotiationId)
                    .orElseThrow(() -> ApiException.notFound(EstablishmentService.NOT_FOUND));
            Instant now = clock.instant();
            if (record.side != Side.CONSUMER
                    || record.offerStatus != OfferStatus.CREATED
                    || record.establishmentStatus != EstablishmentStatus.CREATED) {
                throw ApiException.conflict("The usage contract offer is not open for a decision");
            }
            if (record.decisionRunning(now, settings.decisionMarkerAge())) {
                throw ApiException.conflict("A decision on this usage contract offer is already running");
            }
            record.decisionStartedAt = now;
            store.update(record);
            return record;
        });
    }

    private void clearMarker(String contractNegotiationId) {
        tx.executeWithoutResult(status -> store.find(contractNegotiationId).ifPresent(record -> {
            record.decisionStartedAt = null;
            store.update(record);
        }));
    }

    private void callSigned(String contractNegotiationId, boolean accepted) {
        NeighbourResponse response;
        try {
            response = neighbours
                    .connector()
                    .call(
                            CallKind.REQUEST,
                            HttpMethod.POST,
                            "/signed/{id}/{flag}",
                            null,
                            contractNegotiationId,
                            String.valueOf(accepted));
        } catch (NeighbourException e) {
            throw new StepFailure(Details.CONNECTOR, e);
        }
        if (!response.is2xx()) {
            throw new StepFailure(Details.CONNECTOR, null);
        }
    }
}
