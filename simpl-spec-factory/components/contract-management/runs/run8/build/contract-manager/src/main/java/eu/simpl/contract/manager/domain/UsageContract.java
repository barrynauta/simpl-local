package eu.simpl.contract.manager.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * The usage contract, aggregate root (D2): from the first call this side sees until it ends. Its identity is
 * contractNegotiationId; the offer, the validation result, the lifecycle request and the signatures are its parts.
 * The fields are the stored state; the transitions are the methods below and {@link LifecycleRules}.
 */
@SuppressWarnings("checkstyle:VisibilityModifier")
public class UsageContract {

    public String contractNegotiationId;
    public Side side;
    public UUID contractAgreementId;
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
    public RejectionReason rejectionReason;
    public String validationDetail;
    public Instant validatedAt;
    public LifecycleAction lastRequestAction;
    public String lastRequestReason;
    public RequestedBy lastRequestBy;
    public Instant lastRequestDate;
    public String consumerCredential;
    public String providerCredential;
    public Instant decisionStartedAt;
    public long version;
    public Instant createdDate;
    public Instant lastUpdatedDate;

    /** Ends the establishment without agreement (D5, D6). */
    public void terminateEstablishment() {
        establishmentStatus = EstablishmentStatus.TERMINATED;
        lifecycleStatus = LifecycleStatus.TERMINATED;
        processStatus = ProcessStatus.NONE;
    }

    /** Becomes final and active (D6, D40). */
    public void finalizeEstablishment() {
        establishmentStatus = EstablishmentStatus.FINALIZED;
        lifecycleStatus = LifecycleStatus.ACTIVE;
        processStatus = ProcessStatus.NONE;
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

    /**
     * Tells whether an accept or reject chain is running (D42).
     *
     * @param now current time
     * @param markerAgeSeconds age after which the marker is ignored
     * @return true while the marker is set and young
     */
    public boolean decisionRunning(Instant now, long markerAgeSeconds) {
        return decisionStartedAt != null
                && decisionStartedAt.plusSeconds(markerAgeSeconds).isAfter(now);
    }

    /**
     * Tells whether PUT /verifications may start a validation now (D16).
     *
     * @return true when the record is in the expected state
     */
    public boolean acceptsVerification() {
        if (side == Side.PROVIDER) {
            return (establishmentStatus == EstablishmentStatus.CREATED && validationResult == null)
                    || (establishmentStatus == EstablishmentStatus.FINALIZING
                            && validationResult == ValidationResult.FAILED);
        }
        return establishmentStatus == EstablishmentStatus.FINALIZING
                && (validationResult == null || validationResult == ValidationResult.FAILED);
    }

    /** Records a lifecycle request (D21 lastRequest). */
    public void recordRequest(LifecycleAction action, String reason, RequestedBy by, Instant when) {
        lastRequestAction = action;
        lastRequestReason = reason;
        lastRequestBy = by;
        lastRequestDate = when;
    }
}
