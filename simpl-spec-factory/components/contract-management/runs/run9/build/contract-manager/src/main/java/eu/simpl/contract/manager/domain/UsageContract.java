package eu.simpl.contract.manager.domain;

import java.time.Instant;

/**
 * The usage contract, aggregate root of the Contract Manager (D2, D34). Its parts (offer, validation
 * result, lifecycle request, signatures) change only through it. Identity: contractNegotiationId.
 */
@SuppressWarnings("checkstyle:VisibilityModifier")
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
    public LifecycleStatus lifecycleStatus;
    public ProcessStatus processStatus = ProcessStatus.NONE;
    public OfferStatus offerStatus;
    public Instant expirationDate;
    public Instant consumerSignatureDate;
    public Instant providerSignatureDate;
    public ValidationResult validationResult;
    public RejectionReason rejectionReason;
    public String validationDetail;
    public Instant validatedAt;
    public LifecycleAction lastRequestAction;
    public String lastRequestReason;
    public RequestedBy lastRequestBy;
    public Instant lastRequestDate;
    public String consumerVc;
    public String providerVc;
    public String receivedVc;
    public Instant decisionStartedAt;
    public long version;
    public Instant createdDate;
    public Instant lastUpdatedDate;

    public static UsageContract create(String contractNegotiationId, Side side, Instant now) {
        UsageContract contract = new UsageContract();
        contract.contractNegotiationId = contractNegotiationId;
        contract.side = side;
        contract.createdDate = now;
        contract.lastUpdatedDate = now;
        contract.lifecycleStatus = LifecycleStatus.PENDING;
        return contract;
    }

    /** Sets the establishment status and the lifecycle status it implies (D5). */
    public void establish(EstablishmentStatus status) {
        this.establishmentStatus = status;
        switch (status) {
            case FINALIZED -> {
                lifecycleStatus = LifecycleStatus.ACTIVE;
                processStatus = ProcessStatus.NONE;
            }
            case TERMINATED -> {
                lifecycleStatus = LifecycleStatus.TERMINATED;
                processStatus = ProcessStatus.NONE;
            }
            default -> lifecycleStatus = LifecycleStatus.PENDING;
        }
    }

    public boolean isFinal() {
        return establishmentStatus == EstablishmentStatus.FINALIZED
                || establishmentStatus == EstablishmentStatus.TERMINATED;
    }

    /** Active in the sense of D11: FINALIZED and ACTIVE or SUSPENDED. */
    public boolean isActive() {
        return establishmentStatus == EstablishmentStatus.FINALIZED
                && (lifecycleStatus == LifecycleStatus.ACTIVE || lifecycleStatus == LifecycleStatus.SUSPENDED);
    }

    public void recordValidation(ValidationResult result, RejectionReason reason, String detail, Instant at) {
        this.validationResult = result;
        this.rejectionReason = reason;
        this.validationDetail = detail;
        this.validatedAt = result == ValidationResult.PENDING ? null : at;
    }

    public void recordRequest(LifecycleAction action, String reason, RequestedBy by, Instant at) {
        this.lastRequestAction = action;
        this.lastRequestReason = reason;
        this.lastRequestBy = by;
        this.lastRequestDate = at;
    }

    /** The decision marker of D42 is set and younger than the given age. */
    public boolean decisionRunning(Instant now, java.time.Duration maxAge) {
        return decisionStartedAt != null && decisionStartedAt.plus(maxAge).isAfter(now);
    }
}
