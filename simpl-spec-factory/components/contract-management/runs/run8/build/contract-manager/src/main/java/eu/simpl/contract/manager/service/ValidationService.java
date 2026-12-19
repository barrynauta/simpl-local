package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourFailure;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.common.Times;
import eu.simpl.contract.manager.config.ManagerProperties;
import eu.simpl.contract.manager.config.Neighbours;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.domain.ValidationResult;
import eu.simpl.contract.manager.store.UsageContractRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The asynchronous validation of a received usage contract VC (D16, D17, D47) and its effects (D18, D19, D20, D40,
 * D41).
 */
@Service
public class ValidationService {

    private static final Logger LOG = LoggerFactory.getLogger(ValidationService.class);

    private final UsageContractRepository contracts;
    private final Neighbours neighbours;
    private final CredentialSteps steps;
    private final Notifications notifications;
    private final EstablishmentService establishment;
    private final ProviderSigningService signing;
    private final TransactionTemplate tx;
    private final JsonMapper mapper;
    private final Clock clock;
    private final ManagerProperties properties;
    private final MeterRegistry meters;
    private final Set<String> trustedIssuers;

    public ValidationService(
            UsageContractRepository contracts,
            Neighbours neighbours,
            CredentialSteps steps,
            Notifications notifications,
            EstablishmentService establishment,
            ProviderSigningService signing,
            TransactionTemplate tx,
            JsonMapper mapper,
            Clock clock,
            ManagerProperties properties,
            MeterRegistry meters) {
        this.contracts = contracts;
        this.neighbours = neighbours;
        this.steps = steps;
        this.notifications = notifications;
        this.establishment = establishment;
        this.signing = signing;
        this.tx = tx;
        this.mapper = mapper;
        this.clock = clock;
        this.properties = properties;
        this.meters = meters;
        this.trustedIssuers = new HashSet<>(properties.trustedIssuers());
        for (ValidationResult result : ValidationResult.values()) {
            meters.counter("contract_validation_results", "result", result.name());
        }
    }

    /**
     * Runs one validation and applies its result.
     *
     * @param contractNegotiationId negotiation
     */
    public void validate(String contractNegotiationId) {
        UsageContract record = contracts.find(contractNegotiationId).orElse(null);
        if (record == null || record.validationResult != ValidationResult.PENDING) {
            return;
        }
        ValidationOutcome outcome = evaluate(record);
        if (outcome.result() == ValidationResult.SUCCESS && record.side == Side.CONSUMER) {
            outcome = storeSignedUsageContract(record);
        }
        boolean applied = apply(record.contractNegotiationId, outcome);
        if (applied && outcome.result() == ValidationResult.SUCCESS && record.side == Side.PROVIDER) {
            if (!signing.signAutomatically(contractNegotiationId, 0)) {
                signing.scheduleRetry(contractNegotiationId);
            }
        }
    }

    ValidationOutcome evaluate(UsageContract record) {
        JsonNode vc =
                mapper.readTree(record.side == Side.PROVIDER ? record.consumerCredential : record.providerCredential);
        JsonNode ownSubject = ownSubject(record);
        Optional<RejectionReason> local =
                CredentialChecks.check(record, vc, clock.instant(), properties.clockSkew(), trustedIssuers, ownSubject);
        if (local.isPresent()) {
            return ValidationOutcome.rejected(local.get());
        }
        try {
            Optional<RejectionReason> remote = credentialStatus(record, vc).or(() -> signature(record, vc));
            if (remote.isPresent()) {
                return ValidationOutcome.rejected(remote.get());
            }
        } catch (StepFailure e) {
            return ValidationOutcome.failed(e.detail());
        }
        if (record.side == Side.PROVIDER
                && contracts.otherActiveOrSigned(record.consumerId, record.assetId, record.contractNegotiationId)) {
            return ValidationOutcome.rejected(RejectionReason.EXISTING_USAGE_CONTRACT);
        }
        return ValidationOutcome.success();
    }

    private JsonNode ownSubject(UsageContract record) {
        if (record.side != Side.CONSUMER || record.consumerCredential == null) {
            return null;
        }
        try {
            return mapper.readTree(record.consumerCredential).get("credentialSubject");
        } catch (JacksonException e) {
            return null;
        }
    }

    private Optional<RejectionReason> credentialStatus(UsageContract record, JsonNode vc) {
        Optional<String> id = CredentialChecks.textOf(vc, "id");
        if (id.isEmpty()) {
            return Optional.of(CredentialChecks.trustReason(record.side));
        }
        NeighbourResponse response = call(
                neighbours.vcIssuer(),
                HttpMethod.GET,
                "/credentials/status?id=" + URLEncoder.encode(id.get(), StandardCharsets.UTF_8),
                null,
                CredentialSteps.VC_ISSUER_UNAVAILABLE);
        if (response.status() == 404) {
            return Optional.of(CredentialChecks.trustReason(record.side));
        }
        String status = field(response, "status", CredentialSteps.VC_ISSUER_UNAVAILABLE);
        return "ACTIVE".equals(status) ? Optional.empty() : Optional.of(CredentialChecks.trustReason(record.side));
    }

    private Optional<RejectionReason> signature(UsageContract record, JsonNode vc) {
        NeighbourResponse response = call(
                neighbours.signer(),
                HttpMethod.POST,
                "/signatures/validation",
                mapper.writeValueAsBytes(vc),
                CredentialSteps.SIGNER_UNAVAILABLE);
        String result = field(response, "result", CredentialSteps.SIGNER_UNAVAILABLE);
        if ("VALID".equals(result)) {
            return Optional.empty();
        }
        if ("INVALID".equals(result)) {
            return Optional.of(CredentialChecks.signatureReason(record.side));
        }
        throw new StepFailure("Signer Service could not determine the signature", null);
    }

    private NeighbourResponse call(Neighbour neighbour, HttpMethod method, String path, byte[] body, String detail) {
        try {
            NeighbourResponse response = neighbour.call(Neighbour.Mode.REQUEST, method, path, body, Map.of());
            if (!response.ok() && response.status() != 404) {
                throw new StepFailure(detail, null);
            }
            return response;
        } catch (NeighbourFailure e) {
            throw new StepFailure(detail, e);
        }
    }

    private String field(NeighbourResponse response, String name, String detail) {
        try {
            JsonNode node = mapper.readTree(response.body());
            return CredentialChecks.textOf(node, name).orElseThrow(() -> new StepFailure(detail, null));
        } catch (JacksonException e) {
            throw new StepFailure(detail, e);
        }
    }

    private ValidationOutcome storeSignedUsageContract(UsageContract record) {
        try {
            steps.storeInWallet(mapper.readTree(record.providerCredential), Neighbour.Mode.REQUEST);
            return ValidationOutcome.success();
        } catch (StepFailure e) {
            return ValidationOutcome.failed(e.detail());
        }
    }

    private boolean apply(String contractNegotiationId, ValidationOutcome outcome) {
        Boolean applied = tx.execute(status -> {
            UsageContract record = contracts.find(contractNegotiationId).orElse(null);
            if (record == null || record.validationResult != ValidationResult.PENDING) {
                return false;
            }
            Instant now = clock.instant();
            record.validationResult = outcome.result();
            record.rejectionReason = outcome.reason();
            record.validationDetail = outcome.detail();
            record.validatedAt = now;
            switch (outcome.result()) {
                case REJECTED -> rejected(record);
                case FAILED ->
                    notifications.connector(
                            ConnectorNotification.VALIDATION_FAILED, contractNegotiationId, detailPayload(outcome));
                default -> succeeded(record);
            }
            establishment.save(record);
            return true;
        });
        if (Boolean.TRUE.equals(applied)) {
            meters.counter(
                            "contract_validation_results",
                            "result",
                            outcome.result().name())
                    .increment();
            var event = outcome.result() == ValidationResult.SUCCESS ? LOG.atInfo() : LOG.atWarn();
            event.addKeyValue("contractNegotiationId", contractNegotiationId)
                    .addKeyValue("validationResult", outcome.result())
                    .addKeyValue("rejectionReason", outcome.reason())
                    .log("Validation finished");
        }
        return Boolean.TRUE.equals(applied);
    }

    private void rejected(UsageContract record) {
        record.terminateEstablishment();
        notifications.connector(
                ConnectorNotification.NEGOTIATION_TERMINATED,
                record.contractNegotiationId,
                Map.of("rejectionReason", record.rejectionReason.name()));
        if (record.side == Side.PROVIDER) {
            notifications.email(record.contractNegotiationId, record.rejectionReason.name());
        }
    }

    private void succeeded(UsageContract record) {
        if (record.side == Side.PROVIDER) {
            return;
        }
        JsonNode vc = mapper.readTree(record.providerCredential);
        record.finalizeEstablishment();
        record.expirationDate =
                CredentialChecks.textOf(vc, "validUntil").flatMap(Times::parse).orElse(null);
        record.providerSignatureDate = providerSignatureDate(vc);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(
                "contractAgreementId",
                record.contractAgreementId != null
                        ? record.contractAgreementId.toString()
                        : CredentialChecks.textOf(vc.get("credentialSubject"), CredentialChecks.AGREEMENT_FIELD)
                                .orElse(null));
        notifications.connector(ConnectorNotification.USAGE_CONTRACT_CONFIRMED, record.contractNegotiationId, payload);
    }

    private Instant providerSignatureDate(JsonNode vc) {
        JsonNode proof = vc.get("proof");
        Optional<Instant> created = proof != null && proof.isObject()
                ? CredentialChecks.textOf(proof, "created").flatMap(Times::parse)
                : Optional.empty();
        return created.or(() -> CredentialChecks.textOf(vc, "validFrom").flatMap(Times::parse))
                .orElse(clock.instant());
    }

    private static Map<String, Object> detailPayload(ValidationOutcome outcome) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("rejectionReason", outcome.reason().name());
        payload.put("detail", outcome.detail());
        return payload;
    }
}
