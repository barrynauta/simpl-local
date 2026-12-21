package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.ErrorCode;
import eu.simpl.contract.manager.client.ConnectorNotifier;
import eu.simpl.contract.manager.client.SigningClient;
import eu.simpl.contract.manager.config.CmProperties;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.domain.Vc;
import eu.simpl.contract.manager.persistence.UsageContractRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Provider signing (D18, D40, D41): the VC Issuer issues the Provider's usage contract VC over the Consumer's
 * credentialSubject plus contractAgreementId, the Signer Service signs it, the wallet stores it; the record keeps
 * FINALIZING until the Consumer confirms. Automatic signing is retried 3 times after 1 s, 2 s and 4 s.
 */
@Service
public class ProviderSigningService {

    private static final Logger LOG = LoggerFactory.getLogger(ProviderSigningService.class);

    private final UsageContractRepository repository;
    private final SigningClient signing;
    private final ConnectorNotifier notifier;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final List<Duration> backoff;

    public ProviderSigningService(
            UsageContractRepository repository,
            SigningClient signing,
            ConnectorNotifier notifier,
            TransactionTemplate tx,
            ObjectMapper mapper,
            Clock clock,
            CmProperties props) {
        this.repository = repository;
        this.signing = signing;
        this.notifier = notifier;
        this.tx = tx;
        this.mapper = mapper;
        this.clock = clock;
        this.backoff = props.retryBackoff();
    }

    /** Signs now; a failure leaves the record FINALIZING and is answered 500 with the wallet message (D18, D19). */
    public UsageContract sign(UsageContract record) {
        if (!record.readyForProviderSigning()) {
            throw ApiException.conflict("The usage contract is not ready for Provider signing");
        }
        ObjectNode subject = CredentialChecks.subject(Vc.parse(record.getConsumerCredential()));
        if (subject == null) {
            throw ApiException.serverError(ApiException.SERVER_ERROR_DETAIL, null);
        }
        ObjectNode providerSubject = subject.deepCopy();
        providerSubject.put("contractAgreementId", record.getContractAgreementId());
        ObjectNode signed = signing.sign(signing.issue(providerSubject));
        signing.store(signed);
        String credential = mapper.writeValueAsString(signed);
        return tx.execute(status -> {
            UsageContract current = repository
                    .find(record.getContractNegotiationId())
                    .orElseThrow(() -> ApiException.notFound("Usage contract"));
            if (!current.readyForProviderSigning()) {
                throw ApiException.conflict("The usage contract is not ready for Provider signing");
            }
            current.providerSigned(
                    credential,
                    CredentialChecks.date(signed, "validUntil"),
                    clock.instant().truncatedTo(ChronoUnit.MICROS));
            if (!repository.update(current)) {
                throw ApiException.conflict("The usage contract changed at the same time");
            }
            ObjectNode payload = mapper.createObjectNode();
            payload.set("credential", signed);
            notifier.notifyAfterCommit(current.getContractNegotiationId(), "USAGE_CONTRACT_SIGNED", payload);
            return current;
        });
    }

    /** Automatic signing after a SUCCESS validation, with the post-commit retries of D41. */
    public void signWithRetries(String negotiationId) {
        for (int attempt = 0; attempt <= backoff.size(); attempt++) {
            try {
                UsageContract record = repository.find(negotiationId).orElse(null);
                if (record == null || !record.readyForProviderSigning()) {
                    return;
                }
                sign(record);
                return;
            } catch (ApiException e) {
                if (e.code() == ErrorCode.CONFLICT) {
                    return;
                }
            } catch (RuntimeException e) {
                LOG.atWarn()
                        .addKeyValue("contractNegotiationId", negotiationId)
                        .log("Provider signing attempt failed on the store");
            }
            if (attempt < backoff.size()) {
                pause(backoff.get(attempt));
            }
        }
        LOG.atError()
                .addKeyValue("contractNegotiationId", negotiationId)
                .log("Provider signing failed after retries; the usage contract stays FINALIZING");
    }

    static void pause(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
