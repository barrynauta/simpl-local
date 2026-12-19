package eu.simpl.contract.manager.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The usage contract aggregate root (D2): every change of the record goes through these transitions (D6, D7). */
public class UsageContract extends UsageContractState {

    /** A Provider-side record registered by the existence check (D11). */
    public static UsageContract initiated(
            String negotiationId, String consumerId, String assetId, String providerId, Instant now) {
        UsageContract c = blank(negotiationId, Side.PROVIDER, now);
        c.setConsumerId(consumerId);
        c.setAssetId(assetId);
        c.setProviderId(providerId);
        c.setEstablishmentStatus(EstablishmentStatus.INITIATED);
        return c;
    }

    /** A Provider-side record created by the create call without an earlier existence check (D12). */
    public static UsageContract providerBlank(String negotiationId, Instant now) {
        UsageContract c = blank(negotiationId, Side.PROVIDER, now);
        c.setEstablishmentStatus(EstablishmentStatus.INITIATED);
        return c;
    }

    /** The Consumer-side record created when the usage contract offer arrives (D12). */
    public static UsageContract offerReceived(String negotiationId, String humanReadable, String hash, Instant now) {
        UsageContract c = blank(negotiationId, Side.CONSUMER, now);
        c.setHumanReadable(humanReadable);
        c.setHash(hash);
        c.setEstablishmentStatus(EstablishmentStatus.CREATED);
        c.setOfferStatus(OfferStatus.CREATED);
        return c;
    }

    private static UsageContract blank(String negotiationId, Side side, Instant now) {
        UsageContract c = new UsageContract();
        c.setContractNegotiationId(negotiationId);
        c.setSide(side);
        c.setLifecycleStatus(LifecycleStatus.PENDING);
        c.setProcessStatus(ProcessStatus.NONE);
        c.setCreatedDate(now);
        c.setLastUpdatedDate(now);
        return c;
    }

    public boolean isProvider() {
        return getSide() == Side.PROVIDER;
    }

    public boolean isFinal() {
        return getEstablishmentStatus() == EstablishmentStatus.FINALIZED
                || getEstablishmentStatus() == EstablishmentStatus.TERMINATED;
    }

    /** Active in the sense of D11: FINALIZED and ACTIVE or SUSPENDED. */
    public boolean isActive() {
        return getEstablishmentStatus() == EstablishmentStatus.FINALIZED
                && (getLifecycleStatus() == LifecycleStatus.ACTIVE
                        || getLifecycleStatus() == LifecycleStatus.SUSPENDED);
    }

    /** True when create may move this record to CREATED (D12): a Provider-side INITIATED record. */
    public boolean canBeCreated() {
        return isProvider() && getEstablishmentStatus() == EstablishmentStatus.INITIATED;
    }

    public void created(Instant now) {
        setEstablishmentStatus(EstablishmentStatus.CREATED);
        touch(now);
    }

    /** The establishment timeout ended the usage contract (D41). */
    public void establishmentTimedOut(Instant now) {
        setRejectionReason(RejectionReason.ESTABLISHMENT_TIMEOUT);
        terminateEstablishment(now);
    }

    /** Ends the establishment without an agreement (D6). */
    public void terminateEstablishment(Instant now) {
        setEstablishmentStatus(EstablishmentStatus.TERMINATED);
        setLifecycleStatus(LifecycleStatus.TERMINATED);
        setProcessStatus(ProcessStatus.NONE);
        touch(now);
    }

    /** True when the Consumer may decide on the offer now (D14, D42). */
    public boolean isOpenOffer() {
        return !isProvider()
                && getOfferStatus() == OfferStatus.CREATED
                && getEstablishmentStatus() == EstablishmentStatus.CREATED;
    }

    public boolean decisionRunning(Instant now, Duration markerAge) {
        return getDecisionStartedAt() != null
                && getDecisionStartedAt().plus(markerAge).isAfter(now);
    }

    public void accepted(String consumerCredential, Instant now) {
        setOfferStatus(OfferStatus.ACCEPTED);
        setProcessStatus(ProcessStatus.ACCEPTED);
        setEstablishmentStatus(EstablishmentStatus.FINALIZING);
        setConsumerSignatureDate(now);
        setConsumerCredential(consumerCredential);
        setDecisionStartedAt(null);
        touch(now);
    }

    public void rejected(Instant now) {
        setOfferStatus(OfferStatus.REJECTED);
        setDecisionStartedAt(null);
        terminateEstablishment(now);
    }

    /** True when PUT /verifications may start a validation on this record (D16). */
    public boolean acceptsVerification() {
        ValidationResult result = getValidationResult();
        EstablishmentStatus status = getEstablishmentStatus();
        if (isProvider()) {
            return (status == EstablishmentStatus.CREATED && result == null)
                    || (status == EstablishmentStatus.FINALIZING && result == ValidationResult.FAILED);
        }
        return status == EstablishmentStatus.FINALIZING && (result == null || result == ValidationResult.FAILED);
    }

    public void validationStarted(String receivedCredential, Instant now) {
        if (isProvider()) {
            setConsumerCredential(receivedCredential);
            setEstablishmentStatus(EstablishmentStatus.FINALIZING);
        } else {
            setProviderCredential(receivedCredential);
        }
        setValidation(ValidationResult.PENDING, null, null, null);
        touch(now);
    }

    public void validationRejected(RejectionReason reason, Instant now) {
        setValidation(ValidationResult.REJECTED, reason, reason.detail(), now);
        terminateEstablishment(now);
    }

    public void validationFailed(String detail, Instant now) {
        setValidation(ValidationResult.FAILED, RejectionReason.TECHNICAL_VALIDATION_ERROR, detail, now);
        touch(now);
    }

    /** Provider side: SUCCESS, stays FINALIZING until signing and the Consumer confirmation (D18, D40). */
    public void providerValidationSucceeded(Instant now) {
        setValidation(ValidationResult.SUCCESS, null, null, now);
        touch(now);
    }

    /** Consumer side: SUCCESS and wallet storage make the usage contract FINALIZED and ACTIVE (D6, D19, D40). */
    public void consumerConfirmed(Instant expiration, Instant now) {
        setValidation(ValidationResult.SUCCESS, null, null, now);
        setExpirationDate(expiration);
        finalizeAgreement(now);
    }

    /** True when the Provider may sign now (D18, D40): FINALIZING, SUCCESS, not yet signed. */
    public boolean readyForProviderSigning() {
        return isProvider()
                && getEstablishmentStatus() == EstablishmentStatus.FINALIZING
                && getValidationResult() == ValidationResult.SUCCESS
                && getProviderSignatureDate() == null;
    }

    public void providerSigned(String providerCredential, Instant expiration, Instant now) {
        setProviderCredential(providerCredential);
        setProviderSignatureDate(now);
        setExpirationDate(expiration);
        touch(now);
    }

    /** Provider side: PATCH .../status FINALIZED after the Consumer confirmation (D40). */
    public boolean canBeConfirmed() {
        return isProvider()
                && getEstablishmentStatus() == EstablishmentStatus.FINALIZING
                && getProviderSignatureDate() != null;
    }

    public void finalizeAgreement(Instant now) {
        setEstablishmentStatus(EstablishmentStatus.FINALIZED);
        setLifecycleStatus(LifecycleStatus.ACTIVE);
        setProcessStatus(ProcessStatus.NONE);
        touch(now);
    }

    /** True for INITIATED, CREATED and FINALIZING: the states PATCH .../status TERMINATED ends (D6). */
    public boolean isEstablishing() {
        EstablishmentStatus s = getEstablishmentStatus();
        return s == EstablishmentStatus.INITIATED
                || s == EstablishmentStatus.CREATED
                || s == EstablishmentStatus.FINALIZING;
    }

    public LifecycleRules.State lifecycleState() {
        return new LifecycleRules.State(getLifecycleStatus(), getProcessStatus());
    }

    public Optional<LifecycleRules.State> ownAction(LifecycleAction action) {
        if (getEstablishmentStatus() != EstablishmentStatus.FINALIZED) {
            return Optional.empty();
        }
        return LifecycleRules.own(getSide(), lifecycleState(), action);
    }

    public Optional<LifecycleRules.State> counterpartyAction(LifecycleAction action) {
        if (getEstablishmentStatus() != EstablishmentStatus.FINALIZED) {
            return Optional.empty();
        }
        return LifecycleRules.counterparty(getSide(), lifecycleState(), action);
    }

    public void applyLifecycle(
            LifecycleRules.State next, LifecycleAction action, String reason, RequestedBy by, Instant now) {
        setLifecycleStatus(next.lifecycle());
        setProcessStatus(next.process());
        setLastRequestAction(action);
        setLastRequestReason(reason);
        setLastRequestBy(by);
        setLastRequestDate(now);
        touch(now);
    }

    /** The participant id of the other party (D44). */
    public String counterpartyId() {
        return isProvider() ? getConsumerId() : getProviderId();
    }

    /** The actions the caller may take now (D21): offer decision, lifecycle actions and UPDATE_CONSENT. */
    public List<String> availableActions(boolean canWrite, boolean consentPresent) {
        List<String> actions = new ArrayList<>();
        if (!canWrite) {
            return actions;
        }
        if (isOpenOffer() && getLifecycleStatus() == LifecycleStatus.PENDING) {
            actions.add("ACCEPT_OFFER");
            actions.add("REJECT_OFFER");
        }
        if (getEstablishmentStatus() == EstablishmentStatus.FINALIZED) {
            LifecycleRules.allowed(getSide(), lifecycleState()).forEach(a -> actions.add(a.name()));
        }
        if (isProvider() && consentPresent) {
            actions.add("UPDATE_CONSENT");
        }
        return actions;
    }

    /** True when the establishment timeout of D41 applies to this record. */
    public boolean subjectToEstablishmentTimeout() {
        return isProvider() ? isEstablishing() : getEstablishmentStatus() == EstablishmentStatus.FINALIZING;
    }

    private void setValidation(ValidationResult result, RejectionReason reason, String detail, Instant at) {
        setValidationResult(result);
        setRejectionReason(reason);
        setValidationDetail(detail);
        setValidatedAt(at);
    }

    private void touch(Instant now) {
        setLastUpdatedDate(now);
    }
}
