package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.outbound.DependencyException;
import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.manager.config.Settings;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.CredentialChecks.Outcome;
import eu.simpl.contract.manager.domain.Enums.EstablishmentStatus;
import eu.simpl.contract.manager.domain.Enums.NotificationType;
import eu.simpl.contract.manager.domain.Enums.Side;
import eu.simpl.contract.manager.domain.Enums.ValidationResult;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.neighbour.Neighbours;
import eu.simpl.contract.manager.store.ContractStore;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Runs the asynchronous validation of D16 and applies its effects (D16, D19, D20, D40, D41, D47). */
@Service
public class ValidationService {
    private static final Logger LOG = LoggerFactory.getLogger(ValidationService.class);
    private final ContractStore store;
    private final Neighbours neighbours;
    private final Outbox outbox;
    private final Settings settings;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;
    private final Metrics metrics;

    public ValidationService(
            ContractStore store,
            Neighbours neighbours,
            Outbox outbox,
            Settings settings,
            TransactionTemplate tx,
            ObjectMapper mapper,
            Metrics metrics) {
        this.store = store;
        this.neighbours = neighbours;
        this.outbox = outbox;
        this.settings = settings;
        this.tx = tx;
        this.mapper = mapper;
        this.metrics = metrics;
    }

    public void run(String contractNegotiationId) {
        UsageContract c = store.find(contractNegotiationId).orElse(null);
        if (c == null || c.validationResult != ValidationResult.PENDING || c.receivedCredential == null) {
            return;
        }
        JsonNode vc = mapper.readTree(c.receivedCredential);
        JsonNode own = c.side == Side.CONSUMER ? readOrNull(c.consumerCredential) : null;
        Outcome outcome = CredentialChecks.check(
                c, vc, own, settings.trustedIssuers, Instant.now(), settings.clockSkewSeconds, ports());
        if (outcome.result() == ValidationResult.SUCCESS && c.side == Side.CONSUMER) {
            try {
                neighbours.store(vc);
            } catch (DependencyException e) {
                outcome = new Outcome(ValidationResult.FAILED, RejectionReason.TECHNICAL, e.publicDetail());
            }
        }
        Outcome result = outcome;
        tx.executeWithoutResult(s -> apply(contractNegotiationId, vc, result));
        metrics.validation(result.result()).increment();
        LOG.atInfo()
                .addKeyValue("contractNegotiationId", contractNegotiationId)
                .addKeyValue("result", result.result().name())
                .addKeyValue("rejectionReason", result.reason())
                .log("validation finished");
    }

    private void apply(String id, JsonNode vc, Outcome o) {
        UsageContract c = store.find(id).orElse(null);
        if (c == null || c.validationResult != ValidationResult.PENDING) {
            return;
        }
        Instant now = Times.now();
        c.validationResult = o.result();
        c.rejectionReason = o.reason();
        c.validationDetail = o.detail();
        c.validatedAt = now;
        c.lastUpdatedDate = now;
        switch (o.result()) {
            case REJECTED -> {
                c.establishment(EstablishmentStatus.TERMINATED);
                outbox.notifyConnector(
                        NotificationType.NEGOTIATION_TERMINATED, id, Map.of("rejectionReason", o.reason()));
                if (c.side == Side.PROVIDER) {
                    outbox.email(id, o.reason());
                }
            }
            case FAILED -> {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("rejectionReason", RejectionReason.TECHNICAL);
                Views.put(p, "detail", o.detail());
                outbox.notifyConnector(NotificationType.VALIDATION_FAILED, id, p);
            }
            default -> success(c, vc);
        }
        if (!store.update(c)) {
            throw new IllegalStateException("usage contract changed during validation");
        }
    }

    private void success(UsageContract c, JsonNode vc) {
        String credential = mapper.writeValueAsString(vc);
        if (c.side == Side.PROVIDER) {
            c.consumerCredential = credential;
            outbox.sign(c.contractNegotiationId);
            return;
        }
        c.providerCredential = credential;
        if (c.contractAgreementId == null) {
            c.contractAgreementId = CredentialChecks.text(CredentialChecks.subject(vc), "contractAgreementId");
        }
        c.expirationDate = CredentialChecks.parse(vc.get("validUntil"));
        JsonNode proof = vc.get("proof");
        Instant signedAt = proof != null && proof.isObject() ? CredentialChecks.parse(proof.get("created")) : null;
        c.providerSignatureDate = signedAt != null ? signedAt : c.validatedAt;
        c.establishment(EstablishmentStatus.FINALIZED);
        Map<String, Object> p = new LinkedHashMap<>();
        Views.put(p, "contractAgreementId", c.contractAgreementId);
        outbox.notifyConnector(NotificationType.USAGE_CONTRACT_CONFIRMED, c.contractNegotiationId, p);
    }

    private JsonNode readOrNull(String json) {
        if (json == null) {
            return null;
        }
        try {
            return mapper.readTree(json);
        } catch (JacksonException e) {
            return null;
        }
    }

    private CredentialChecks.Ports ports() {
        return new CredentialChecks.Ports() {
            @Override
            public String credentialStatus(String credentialId) {
                return neighbours.credentialStatus(credentialId);
            }

            @Override
            public String signatureResult(JsonNode credential) {
                return neighbours.validateSignature(credential);
            }

            @Override
            public boolean otherActiveOrSigned(UsageContract contract) {
                return store.otherActiveOrSigned(contract.consumerId, contract.assetId, contract.contractNegotiationId);
            }
        };
    }
}
