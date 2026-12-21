package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.Enums.EstablishmentStatus;
import eu.simpl.contract.manager.domain.Enums.NotificationType;
import eu.simpl.contract.manager.domain.Enums.Side;
import eu.simpl.contract.manager.domain.Enums.ValidationResult;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.neighbour.Neighbours;
import eu.simpl.contract.manager.store.ContractStore;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Provider signing (D18, D40): issue, sign, store in the Provider wallet, then record providerSignatureDate; the
 * record stays FINALIZING until the Consumer confirms. Commit point after wallet storage (D33).
 */
@Service
public class SigningService {
    private final ContractStore store;
    private final Neighbours neighbours;
    private final Outbox outbox;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;

    public SigningService(
            ContractStore store, Neighbours neighbours, Outbox outbox, TransactionTemplate tx, ObjectMapper mapper) {
        this.store = store;
        this.neighbours = neighbours;
        this.outbox = outbox;
        this.tx = tx;
        this.mapper = mapper;
    }

    public static boolean readyToSign(UsageContract c) {
        return c.side == Side.PROVIDER
                && c.establishmentStatus == EstablishmentStatus.FINALIZING
                && c.validationResult == ValidationResult.SUCCESS
                && c.providerSignatureDate == null;
    }

    /** Signs now; throws DependencyException when a neighbour fails and ApiException 409 when not ready. */
    public void sign(String contractNegotiationId) {
        UsageContract c =
                store.find(contractNegotiationId).orElseThrow(() -> ApiException.notFound("No usage contract exists."));
        if (!readyToSign(c)) {
            throw ApiException.conflict("The usage contract is not ready for Provider signing.");
        }
        JsonNode consumerVc =
                mapper.readTree(c.consumerCredential == null ? c.receivedCredential : c.consumerCredential);
        JsonNode s = CredentialChecks.subject(consumerVc);
        ObjectNode subject = s != null && s.isObject() ? ((ObjectNode) s).deepCopy() : mapper.createObjectNode();
        subject.put("contractAgreementId", c.contractAgreementId);
        JsonNode signed = neighbours.sign(neighbours.issue(subject));
        neighbours.store(signed);
        String credential = mapper.writeValueAsString(signed);
        tx.executeWithoutResult(st -> {
            UsageContract fresh = store.find(contractNegotiationId).orElseThrow();
            if (!readyToSign(fresh)) {
                throw ApiException.conflict("The usage contract was signed or changed meanwhile.");
            }
            Instant now = Times.now();
            fresh.providerSignatureDate = now;
            fresh.providerCredential = credential;
            fresh.expirationDate = CredentialChecks.parse(signed.get("validUntil"));
            fresh.lastUpdatedDate = now;
            if (!store.update(fresh)) {
                throw ApiException.conflict("The usage contract was changed meanwhile.");
            }
            outbox.notifyConnector(
                    NotificationType.USAGE_CONTRACT_SIGNED, contractNegotiationId, Map.of("credential", signed));
        });
    }
}
