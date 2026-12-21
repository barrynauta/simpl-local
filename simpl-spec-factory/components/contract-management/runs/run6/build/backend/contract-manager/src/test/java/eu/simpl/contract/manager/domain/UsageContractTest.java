package eu.simpl.contract.manager.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** State checks of the usage contract record (D6, D11, D14, D16, D21, D40 to D42). */
class UsageContractTest {

    static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    UsageContract provider(EstablishmentStatus status) {
        UsageContract c = UsageContract.initiated("n-1", "did:web:c", "a-1", "did:web:p", NOW);
        c.setEstablishmentStatus(status);
        return c;
    }

    UsageContract consumer() {
        UsageContract c = UsageContract.offerReceived("n-2", "<p>x</p>", "h", NOW);
        c.setProviderId("did:web:p");
        c.setConsumerId("did:web:c");
        return c;
    }

    @Test
    void factoriesSetTheStartState() {
        UsageContract p = UsageContract.providerBlank("n", NOW);
        assertThat(p.isProvider()).isTrue();
        assertThat(p.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.INITIATED);
        assertThat(p.getLifecycleStatus()).isEqualTo(LifecycleStatus.PENDING);
        assertThat(p.getProcessStatus()).isEqualTo(ProcessStatus.NONE);
        assertThat(p.getCreatedDate()).isEqualTo(NOW);
        assertThat(p.canBeCreated()).isTrue();
        UsageContract c = consumer();
        assertThat(c.isProvider()).isFalse();
        assertThat(c.canBeCreated()).isFalse();
        assertThat(c.isOpenOffer()).isTrue();
        assertThat(c.getOfferStatus()).isEqualTo(OfferStatus.CREATED);
        assertThat(c.counterpartyId()).isEqualTo("did:web:p");
        assertThat(provider(EstablishmentStatus.CREATED).counterpartyId()).isEqualTo("did:web:c");
    }

    @Test
    void finalAndActive() {
        UsageContract c = provider(EstablishmentStatus.FINALIZED);
        assertThat(c.isFinal()).isTrue();
        assertThat(c.isActive()).isFalse();
        c.setLifecycleStatus(LifecycleStatus.ACTIVE);
        assertThat(c.isActive()).isTrue();
        c.setLifecycleStatus(LifecycleStatus.SUSPENDED);
        assertThat(c.isActive()).isTrue();
        c.setLifecycleStatus(LifecycleStatus.REVOKED);
        assertThat(c.isActive()).isFalse();
        assertThat(provider(EstablishmentStatus.TERMINATED).isFinal()).isTrue();
        assertThat(provider(EstablishmentStatus.CREATED).isFinal()).isFalse();
        assertThat(provider(EstablishmentStatus.CREATED).isActive()).isFalse();
    }

    @Test
    void establishingAndTimeoutScope() {
        for (EstablishmentStatus s : new EstablishmentStatus[] {
            EstablishmentStatus.INITIATED, EstablishmentStatus.CREATED, EstablishmentStatus.FINALIZING
        }) {
            assertThat(provider(s).isEstablishing()).isTrue();
            assertThat(provider(s).subjectToEstablishmentTimeout()).isTrue();
        }
        assertThat(provider(EstablishmentStatus.FINALIZED).isEstablishing()).isFalse();
        assertThat(provider(EstablishmentStatus.TERMINATED).subjectToEstablishmentTimeout())
                .isFalse();
        UsageContract c = consumer();
        assertThat(c.subjectToEstablishmentTimeout()).isFalse();
        c.setEstablishmentStatus(EstablishmentStatus.FINALIZING);
        assertThat(c.subjectToEstablishmentTimeout()).isTrue();
    }

    @Test
    void timeoutAndTermination() {
        UsageContract c = provider(EstablishmentStatus.CREATED);
        c.setProcessStatus(ProcessStatus.ACCEPTED);
        Instant later = NOW.plusSeconds(5);
        c.establishmentTimedOut(later);
        assertThat(c.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.TERMINATED);
        assertThat(c.getLifecycleStatus()).isEqualTo(LifecycleStatus.TERMINATED);
        assertThat(c.getProcessStatus()).isEqualTo(ProcessStatus.NONE);
        assertThat(c.getRejectionReason()).isEqualTo(RejectionReason.ESTABLISHMENT_TIMEOUT);
        assertThat(c.getLastUpdatedDate()).isEqualTo(later);
    }

    @Test
    void offerDecision() {
        UsageContract c = consumer();
        assertThat(c.decisionRunning(NOW, Duration.ofSeconds(60))).isFalse();
        c.setDecisionStartedAt(NOW);
        assertThat(c.decisionRunning(NOW.plusSeconds(59), Duration.ofSeconds(60)))
                .isTrue();
        assertThat(c.decisionRunning(NOW.plusSeconds(60), Duration.ofSeconds(60)))
                .isFalse();
        c.accepted("{}", NOW.plusSeconds(1));
        assertThat(c.getOfferStatus()).isEqualTo(OfferStatus.ACCEPTED);
        assertThat(c.getProcessStatus()).isEqualTo(ProcessStatus.ACCEPTED);
        assertThat(c.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.FINALIZING);
        assertThat(c.getConsumerSignatureDate()).isEqualTo(NOW.plusSeconds(1));
        assertThat(c.getDecisionStartedAt()).isNull();
        assertThat(c.isOpenOffer()).isFalse();
        UsageContract r = consumer();
        r.setDecisionStartedAt(NOW);
        r.rejected(NOW);
        assertThat(r.getOfferStatus()).isEqualTo(OfferStatus.REJECTED);
        assertThat(r.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.TERMINATED);
        assertThat(r.getDecisionStartedAt()).isNull();
        UsageContract created = consumer();
        created.setEstablishmentStatus(EstablishmentStatus.FINALIZING);
        assertThat(created.isOpenOffer()).isFalse();
    }

    @Test
    void verificationWindows() {
        UsageContract p = provider(EstablishmentStatus.CREATED);
        assertThat(p.acceptsVerification()).isTrue();
        p.validationStarted("{\"vc\":1}", NOW);
        assertThat(p.getValidationResult()).isEqualTo(ValidationResult.PENDING);
        assertThat(p.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.FINALIZING);
        assertThat(p.getConsumerCredential()).isEqualTo("{\"vc\":1}");
        assertThat(p.acceptsVerification()).isFalse();
        p.validationFailed("down", NOW);
        assertThat(p.getRejectionReason()).isEqualTo(RejectionReason.TECHNICAL_VALIDATION_ERROR);
        assertThat(p.getValidationDetail()).isEqualTo("down");
        assertThat(p.acceptsVerification()).isTrue();
        p.providerValidationSucceeded(NOW);
        assertThat(p.getValidationResult()).isEqualTo(ValidationResult.SUCCESS);
        assertThat(p.getRejectionReason()).isNull();
        assertThat(p.readyForProviderSigning()).isTrue();
        assertThat(p.canBeConfirmed()).isFalse();
        p.providerSigned("{\"signed\":1}", NOW.plusSeconds(100), NOW);
        assertThat(p.readyForProviderSigning()).isFalse();
        assertThat(p.canBeConfirmed()).isTrue();
        assertThat(p.getExpirationDate()).isEqualTo(NOW.plusSeconds(100));
        UsageContract rejected = provider(EstablishmentStatus.CREATED);
        rejected.validationStarted("{}", NOW);
        rejected.validationRejected(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH, NOW);
        assertThat(rejected.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.TERMINATED);
        assertThat(rejected.getValidationDetail()).isEqualTo(RejectionReason.PAYLOAD_INTEGRITY_MISMATCH.detail());
        assertThat(rejected.acceptsVerification()).isFalse();
        assertThat(provider(EstablishmentStatus.INITIATED).acceptsVerification())
                .isFalse();
        assertThat(provider(EstablishmentStatus.FINALIZING).acceptsVerification())
                .isFalse();
    }

    @Test
    void consumerVerification() {
        UsageContract c = consumer();
        assertThat(c.acceptsVerification()).isFalse();
        c.accepted("{\"own\":1}", NOW);
        assertThat(c.acceptsVerification()).isTrue();
        c.validationStarted("{\"provider\":1}", NOW);
        assertThat(c.getProviderCredential()).isEqualTo("{\"provider\":1}");
        assertThat(c.getConsumerCredential()).isEqualTo("{\"own\":1}");
        assertThat(c.acceptsVerification()).isFalse();
        c.consumerConfirmed(NOW.plusSeconds(10), NOW);
        assertThat(c.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.FINALIZED);
        assertThat(c.getLifecycleStatus()).isEqualTo(LifecycleStatus.ACTIVE);
        assertThat(c.getExpirationDate()).isEqualTo(NOW.plusSeconds(10));
        assertThat(c.readyForProviderSigning()).isFalse();
        assertThat(c.canBeConfirmed()).isFalse();
    }

    @Test
    void lifecycleNeedsAFinalisedRecord() {
        UsageContract c = provider(EstablishmentStatus.CREATED);
        assertThat(c.ownAction(LifecycleAction.TERMINATE)).isEmpty();
        assertThat(c.counterpartyAction(LifecycleAction.REQUEST_REVOCATION)).isEmpty();
        c.finalizeAgreement(NOW);
        assertThat(c.ownAction(LifecycleAction.SUSPEND)).isPresent();
        assertThat(c.counterpartyAction(LifecycleAction.REQUEST_REVOCATION)).isPresent();
        c.applyLifecycle(
                new LifecycleRules.State(LifecycleStatus.SUSPENDED, ProcessStatus.NONE),
                LifecycleAction.SUSPEND,
                "late",
                RequestedBy.SELF,
                NOW.plusSeconds(3));
        assertThat(c.getLifecycleStatus()).isEqualTo(LifecycleStatus.SUSPENDED);
        assertThat(c.getLastRequestAction()).isEqualTo(LifecycleAction.SUSPEND);
        assertThat(c.getLastRequestReason()).isEqualTo("late");
        assertThat(c.getLastRequestBy()).isEqualTo(RequestedBy.SELF);
        assertThat(c.getLastRequestDate()).isEqualTo(NOW.plusSeconds(3));
        assertThat(c.getLastUpdatedDate()).isEqualTo(NOW.plusSeconds(3));
    }

    @Test
    void availableActions() {
        UsageContract c = consumer();
        assertThat(c.availableActions(false, false)).isEmpty();
        assertThat(c.availableActions(true, false)).containsExactly("ACCEPT_OFFER", "REJECT_OFFER");
        c.setLifecycleStatus(LifecycleStatus.TERMINATED);
        assertThat(c.availableActions(true, false)).isEmpty();
        UsageContract p = provider(EstablishmentStatus.FINALIZED);
        p.setLifecycleStatus(LifecycleStatus.ACTIVE);
        assertThat(p.availableActions(true, true))
                .containsExactly("REQUEST_REVOCATION", "SUSPEND", "TERMINATE", "UPDATE_CONSENT");
        assertThat(p.availableActions(true, false)).doesNotContain("UPDATE_CONSENT");
        assertThat(provider(EstablishmentStatus.CREATED).availableActions(true, true))
                .containsExactly("UPDATE_CONSENT");
        assertThat(consumer().availableActions(true, true)).doesNotContain("UPDATE_CONSENT");
    }

    @Test
    void rejectionReasonsBySide() {
        assertThat(RejectionReason.trustIssue(Side.PROVIDER))
                .isEqualTo(RejectionReason.CONSUMER_CREDENTIAL_TRUST_ISSUE);
        assertThat(RejectionReason.trustIssue(Side.CONSUMER))
                .isEqualTo(RejectionReason.PROVIDER_CREDENTIAL_TRUST_ISSUE);
        assertThat(RejectionReason.invalidSignature(Side.PROVIDER))
                .isEqualTo(RejectionReason.INVALID_CONSUMER_SIGNATURE);
        assertThat(RejectionReason.invalidSignature(Side.CONSUMER))
                .isEqualTo(RejectionReason.INVALID_PROVIDER_SIGNATURE);
        for (RejectionReason r : RejectionReason.values()) {
            assertThat(r.detail()).isNotBlank();
        }
    }
}
