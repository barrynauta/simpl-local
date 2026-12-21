package eu.simpl.contract.manager.domain;

import eu.simpl.contract.manager.domain.Enums.EstablishmentStatus;
import eu.simpl.contract.manager.domain.Enums.LifecycleAction;
import eu.simpl.contract.manager.domain.Enums.LifecycleStatus;
import eu.simpl.contract.manager.domain.Enums.OfferStatus;
import eu.simpl.contract.manager.domain.Enums.ProcessStatus;
import eu.simpl.contract.manager.domain.Enums.RequestedBy;
import eu.simpl.contract.manager.domain.Enums.Side;
import eu.simpl.contract.manager.domain.Enums.ValidationResult;
import java.time.Instant;

/**
 * The usage contract, aggregate root of Contract Management (D2). Its identity is contractNegotiationId; the offer,
 * the validation result, the lifecycle request and the signatures are its parts. CDM class
 * CDM:contract-manager-be:ContractAgreement (to be renamed UsageContract, glossary).
 */
public class UsageContract {
    public String contractNegotiationId;
    public Side side;
    public String contractAgreementId;
    public String contractDefinitionId;
    public String contractOfferId;
    public String assetId;
    public String providerId;
    public String consumerId;
    public String resourceName;
    public String providerName;
    public String consumerName;
    public String humanReadable;
    public String offerHash;
    public EstablishmentStatus establishmentStatus;
    public LifecycleStatus lifecycleStatus = LifecycleStatus.PENDING;
    public ProcessStatus processStatus = ProcessStatus.NONE;
    public OfferStatus offerStatus;
    public Instant expirationDate;
    public Instant consumerSignatureDate;
    public Instant providerSignatureDate;
    public ValidationResult validationResult;
    public String rejectionReason;
    public String validationDetail;
    public Instant validatedAt;
    public LifecycleAction lastRequestAction;
    public String lastRequestReason;
    public RequestedBy lastRequestBy;
    public Instant lastRequestDate;
    /** The Consumer's usage contract VC (signed usage contract offer). */
    public String consumerCredential;
    /** The Provider's usage contract VC (signed usage contract). */
    public String providerCredential;
    /** The credential last received on PUT /verifications, waiting for validation. */
    public String receivedCredential;

    public Instant decisionStartedAt;
    public long version;
    public Instant createdDate;
    public Instant lastUpdatedDate;

    /** Sets the establishment status and the lifecycle status it implies (D5). */
    public void establishment(EstablishmentStatus status) {
        this.establishmentStatus = status;
        switch (status) {
            case FINALIZED -> {
                this.lifecycleStatus = LifecycleStatus.ACTIVE;
                this.processStatus = ProcessStatus.NONE;
            }
            case TERMINATED -> {
                this.lifecycleStatus = LifecycleStatus.TERMINATED;
                this.processStatus = ProcessStatus.NONE;
            }
            default -> this.lifecycleStatus = LifecycleStatus.PENDING;
        }
    }

    /** Active in the sense of D11: FINALIZED and ACTIVE or SUSPENDED. */
    public boolean isActive() {
        return establishmentStatus == EstablishmentStatus.FINALIZED
                && (lifecycleStatus == LifecycleStatus.ACTIVE || lifecycleStatus == LifecycleStatus.SUSPENDED);
    }

    /** The accept marker of D42 is set and younger than the given age in seconds. */
    public boolean decisionRunning(Instant now, long maxAgeSeconds) {
        return decisionStartedAt != null
                && decisionStartedAt.plusSeconds(maxAgeSeconds).isAfter(now);
    }
}
