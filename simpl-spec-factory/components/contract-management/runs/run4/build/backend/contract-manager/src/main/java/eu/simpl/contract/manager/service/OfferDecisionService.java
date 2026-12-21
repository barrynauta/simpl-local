package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.manager.client.ConnectorNotifier;
import eu.simpl.contract.manager.client.PartyClient;
import eu.simpl.contract.manager.client.SigningClient;
import eu.simpl.contract.manager.config.CmProperties;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.persistence.UsageContractRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * The Consumer's offer decision (D14): accept signs synchronously (issue, sign, wallet, connector /signed/true) and
 * commits only when all five steps succeeded (D33); reject calls /signed/false and terminates. A running accept is
 * marked so that a second decision answers 409 (D42).
 */
@Service
public class OfferDecisionService {

    private static final Logger LOG = LoggerFactory.getLogger(OfferDecisionService.class);

    private final UsageContractRepository repository;
    private final SigningClient signing;
    private final PartyClient parties;
    private final ConnectorNotifier notifier;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final Duration markerAge;

    public OfferDecisionService(
            UsageContractRepository repository,
            SigningClient signing,
            PartyClient parties,
            ConnectorNotifier notifier,
            TransactionTemplate tx,
            ObjectMapper mapper,
            Clock clock,
            CmProperties props) {
        this.repository = repository;
        this.signing = signing;
        this.parties = parties;
        this.notifier = notifier;
        this.tx = tx;
        this.mapper = mapper;
        this.clock = clock;
        this.markerAge = props.acceptMarkerAge();
    }

    Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    public void decide(String negotiationId, boolean accept) {
        UsageContract record =
                repository.find(negotiationId).orElseThrow(() -> ApiException.notFound("Usage contract"));
        if (!record.isOpenOffer() || record.decisionRunning(now(), markerAge)) {
            throw ApiException.conflict("The usage contract offer is not open for a decision");
        }
        if (accept) {
            accept(record);
        } else {
            reject(record);
        }
    }

    void accept(UsageContract record) {
        record.setDecisionStartedAt(now());
        if (!repository.update(record)) {
            throw ApiException.conflict("The usage contract offer is not open for a decision");
        }
        ObjectNode signed;
        try {
            ObjectNode issued = signing.issue(subject(record));
            signed = signing.sign(issued);
            signing.store(signed);
            parties.signed(record.getContractNegotiationId(), true);
        } catch (ApiException e) {
            clearMarker(record);
            throw e;
        }
        String credential = mapper.writeValueAsString(signed);
        tx.executeWithoutResult(status -> {
            record.accepted(credential, now());
            if (!repository.update(record)) {
                throw ApiException.serverError(ApiException.SERVER_ERROR_DETAIL, null);
            }
            ObjectNode payload = mapper.createObjectNode();
            payload.set("credential", signed);
            notifier.notifyAfterCommit(record.getContractNegotiationId(), "USAGE_CONTRACT_OFFER_SIGNED", payload);
        });
    }

    void reject(UsageContract record) {
        parties.signed(record.getContractNegotiationId(), false);
        record.rejected(now());
        if (!repository.update(record)) {
            throw ApiException.conflict("The usage contract offer changed at the same time");
        }
    }

    /** The credentialSubject of the Consumer's usage contract VC (D17). */
    ObjectNode subject(UsageContract r) {
        ObjectNode subject = mapper.createObjectNode().put("contractNegotiationId", r.getContractNegotiationId());
        putIfPresent(subject, "assetId", r.getAssetId());
        putIfPresent(subject, "providerId", r.getProviderId());
        putIfPresent(subject, "consumerId", r.getConsumerId());
        putIfPresent(subject, "contractAgreementId", r.getContractAgreementId());
        return subject.put("offerHash", r.getHash());
    }

    static void putIfPresent(ObjectNode node, String field, String value) {
        if (value != null) {
            node.put(field, value);
        }
    }

    private void clearMarker(UsageContract record) {
        try {
            record.setDecisionStartedAt(null);
            repository.update(record);
        } catch (RuntimeException e) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", record.getContractNegotiationId())
                    .log("Accept marker could not be cleared; it expires on its own");
        }
    }
}
