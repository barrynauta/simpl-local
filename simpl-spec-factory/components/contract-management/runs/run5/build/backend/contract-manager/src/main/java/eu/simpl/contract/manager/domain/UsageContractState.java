package eu.simpl.contract.manager.domain;

import java.time.Instant;

/**
 * Persistent state of the usage contract aggregate (D2, D34): one row per contractNegotiationId. The transitions
 * live in {@link UsageContract}; this class only holds the attributes.
 */
public class UsageContractState {

    private String contractNegotiationId;
    private Side side;
    private String contractAgreementId;
    private String contractDefinitionId;
    private String contractOfferId;
    private String assetId;
    private String providerId;
    private String consumerId;
    private String resourceName;
    private String providerName;
    private String consumerName;
    private String humanReadable;
    private String hash;
    private EstablishmentStatus establishmentStatus;
    private LifecycleStatus lifecycleStatus;
    private ProcessStatus processStatus;
    private OfferStatus offerStatus;
    private Instant consumerSignatureDate;
    private Instant providerSignatureDate;
    private Instant expirationDate;
    private ValidationResult validationResult;
    private RejectionReason rejectionReason;
    private String validationDetail;
    private Instant validatedAt;
    private LifecycleAction lastRequestAction;
    private String lastRequestReason;
    private RequestedBy lastRequestBy;
    private Instant lastRequestDate;
    private String consumerCredential;
    private String providerCredential;
    private Instant decisionStartedAt;
    private long version;
    private Instant createdDate;
    private Instant lastUpdatedDate;

    public String getContractNegotiationId() {
        return contractNegotiationId;
    }

    public void setContractNegotiationId(String contractNegotiationId) {
        this.contractNegotiationId = contractNegotiationId;
    }

    public Side getSide() {
        return side;
    }

    public void setSide(Side side) {
        this.side = side;
    }

    public String getContractAgreementId() {
        return contractAgreementId;
    }

    public void setContractAgreementId(String contractAgreementId) {
        this.contractAgreementId = contractAgreementId;
    }

    public String getContractDefinitionId() {
        return contractDefinitionId;
    }

    public void setContractDefinitionId(String contractDefinitionId) {
        this.contractDefinitionId = contractDefinitionId;
    }

    public String getContractOfferId() {
        return contractOfferId;
    }

    public void setContractOfferId(String contractOfferId) {
        this.contractOfferId = contractOfferId;
    }

    public String getAssetId() {
        return assetId;
    }

    public void setAssetId(String assetId) {
        this.assetId = assetId;
    }

    public String getProviderId() {
        return providerId;
    }

    public void setProviderId(String providerId) {
        this.providerId = providerId;
    }

    public String getConsumerId() {
        return consumerId;
    }

    public void setConsumerId(String consumerId) {
        this.consumerId = consumerId;
    }

    public String getResourceName() {
        return resourceName;
    }

    public void setResourceName(String resourceName) {
        this.resourceName = resourceName;
    }

    public String getProviderName() {
        return providerName;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public String getConsumerName() {
        return consumerName;
    }

    public void setConsumerName(String consumerName) {
        this.consumerName = consumerName;
    }

    public String getHumanReadable() {
        return humanReadable;
    }

    public void setHumanReadable(String humanReadable) {
        this.humanReadable = humanReadable;
    }

    public String getHash() {
        return hash;
    }

    public void setHash(String hash) {
        this.hash = hash;
    }

    public EstablishmentStatus getEstablishmentStatus() {
        return establishmentStatus;
    }

    public void setEstablishmentStatus(EstablishmentStatus establishmentStatus) {
        this.establishmentStatus = establishmentStatus;
    }

    public LifecycleStatus getLifecycleStatus() {
        return lifecycleStatus;
    }

    public void setLifecycleStatus(LifecycleStatus lifecycleStatus) {
        this.lifecycleStatus = lifecycleStatus;
    }

    public ProcessStatus getProcessStatus() {
        return processStatus;
    }

    public void setProcessStatus(ProcessStatus processStatus) {
        this.processStatus = processStatus;
    }

    public OfferStatus getOfferStatus() {
        return offerStatus;
    }

    public void setOfferStatus(OfferStatus offerStatus) {
        this.offerStatus = offerStatus;
    }

    public Instant getConsumerSignatureDate() {
        return consumerSignatureDate;
    }

    public void setConsumerSignatureDate(Instant consumerSignatureDate) {
        this.consumerSignatureDate = consumerSignatureDate;
    }

    public Instant getProviderSignatureDate() {
        return providerSignatureDate;
    }

    public void setProviderSignatureDate(Instant providerSignatureDate) {
        this.providerSignatureDate = providerSignatureDate;
    }

    public Instant getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(Instant expirationDate) {
        this.expirationDate = expirationDate;
    }

    public ValidationResult getValidationResult() {
        return validationResult;
    }

    public void setValidationResult(ValidationResult validationResult) {
        this.validationResult = validationResult;
    }

    public RejectionReason getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(RejectionReason rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public String getValidationDetail() {
        return validationDetail;
    }

    public void setValidationDetail(String validationDetail) {
        this.validationDetail = validationDetail;
    }

    public Instant getValidatedAt() {
        return validatedAt;
    }

    public void setValidatedAt(Instant validatedAt) {
        this.validatedAt = validatedAt;
    }

    public LifecycleAction getLastRequestAction() {
        return lastRequestAction;
    }

    public void setLastRequestAction(LifecycleAction lastRequestAction) {
        this.lastRequestAction = lastRequestAction;
    }

    public String getLastRequestReason() {
        return lastRequestReason;
    }

    public void setLastRequestReason(String lastRequestReason) {
        this.lastRequestReason = lastRequestReason;
    }

    public RequestedBy getLastRequestBy() {
        return lastRequestBy;
    }

    public void setLastRequestBy(RequestedBy lastRequestBy) {
        this.lastRequestBy = lastRequestBy;
    }

    public Instant getLastRequestDate() {
        return lastRequestDate;
    }

    public void setLastRequestDate(Instant lastRequestDate) {
        this.lastRequestDate = lastRequestDate;
    }

    public String getConsumerCredential() {
        return consumerCredential;
    }

    public void setConsumerCredential(String consumerCredential) {
        this.consumerCredential = consumerCredential;
    }

    public String getProviderCredential() {
        return providerCredential;
    }

    public void setProviderCredential(String providerCredential) {
        this.providerCredential = providerCredential;
    }

    public Instant getDecisionStartedAt() {
        return decisionStartedAt;
    }

    public void setDecisionStartedAt(Instant decisionStartedAt) {
        this.decisionStartedAt = decisionStartedAt;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }

    public Instant getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(Instant createdDate) {
        this.createdDate = createdDate;
    }

    public Instant getLastUpdatedDate() {
        return lastUpdatedDate;
    }

    public void setLastUpdatedDate(Instant lastUpdatedDate) {
        this.lastUpdatedDate = lastUpdatedDate;
    }
}
