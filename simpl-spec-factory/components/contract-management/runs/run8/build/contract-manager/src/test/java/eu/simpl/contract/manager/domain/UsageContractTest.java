package eu.simpl.contract.manager.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class UsageContractTest {

    private static UsageContract contract(Side side, EstablishmentStatus status, ValidationResult result) {
        UsageContract c = new UsageContract();
        c.side = side;
        c.establishmentStatus = status;
        c.validationResult = result;
        return c;
    }

    @Test
    void terminateAndFinalize() {
        UsageContract c = contract(Side.PROVIDER, EstablishmentStatus.CREATED, null);
        c.processStatus = ProcessStatus.REVOCATION_PENDING;
        c.terminateEstablishment();
        assertThat(c.establishmentStatus).isEqualTo(EstablishmentStatus.TERMINATED);
        assertThat(c.lifecycleStatus).isEqualTo(LifecycleStatus.TERMINATED);
        assertThat(c.processStatus).isEqualTo(ProcessStatus.NONE);
        assertThat(c.isFinal()).isTrue();
        assertThat(c.isActive()).isFalse();
        c.processStatus = ProcessStatus.REVOCATION_PENDING;
        c.finalizeEstablishment();
        assertThat(c.establishmentStatus).isEqualTo(EstablishmentStatus.FINALIZED);
        assertThat(c.lifecycleStatus).isEqualTo(LifecycleStatus.ACTIVE);
        assertThat(c.processStatus).isEqualTo(ProcessStatus.NONE);
        assertThat(c.isFinal()).isTrue();
        assertThat(c.isActive()).isTrue();
        c.lifecycleStatus = LifecycleStatus.SUSPENDED;
        assertThat(c.isActive()).isTrue();
        c.lifecycleStatus = LifecycleStatus.REVOKED;
        assertThat(c.isActive()).isFalse();
    }

    @Test
    void openStatusesAreNotFinal() {
        assertThat(contract(Side.PROVIDER, EstablishmentStatus.INITIATED, null).isFinal())
                .isFalse();
        assertThat(contract(Side.PROVIDER, EstablishmentStatus.CREATED, null).isFinal())
                .isFalse();
        assertThat(contract(Side.PROVIDER, EstablishmentStatus.FINALIZING, null).isFinal())
                .isFalse();
        UsageContract finalizing = contract(Side.PROVIDER, EstablishmentStatus.FINALIZING, null);
        finalizing.lifecycleStatus = LifecycleStatus.ACTIVE;
        assertThat(finalizing.isActive()).isFalse();
    }

    @Test
    void decisionMarkerExpires() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        UsageContract c = contract(Side.CONSUMER, EstablishmentStatus.CREATED, null);
        assertThat(c.decisionRunning(now, 60)).isFalse();
        c.decisionStartedAt = now.minusSeconds(59);
        assertThat(c.decisionRunning(now, 60)).isTrue();
        c.decisionStartedAt = now.minusSeconds(60);
        assertThat(c.decisionRunning(now, 60)).isFalse();
    }

    @Test
    void verificationAcceptance() {
        assertThat(contract(Side.PROVIDER, EstablishmentStatus.CREATED, null).acceptsVerification())
                .isTrue();
        assertThat(contract(Side.PROVIDER, EstablishmentStatus.CREATED, ValidationResult.PENDING)
                        .acceptsVerification())
                .isFalse();
        assertThat(contract(Side.PROVIDER, EstablishmentStatus.FINALIZING, ValidationResult.FAILED)
                        .acceptsVerification())
                .isTrue();
        assertThat(contract(Side.PROVIDER, EstablishmentStatus.FINALIZING, ValidationResult.SUCCESS)
                        .acceptsVerification())
                .isFalse();
        assertThat(contract(Side.PROVIDER, EstablishmentStatus.INITIATED, null).acceptsVerification())
                .isFalse();
        assertThat(contract(Side.CONSUMER, EstablishmentStatus.FINALIZING, null).acceptsVerification())
                .isTrue();
        assertThat(contract(Side.CONSUMER, EstablishmentStatus.FINALIZING, ValidationResult.FAILED)
                        .acceptsVerification())
                .isTrue();
        assertThat(contract(Side.CONSUMER, EstablishmentStatus.FINALIZING, ValidationResult.PENDING)
                        .acceptsVerification())
                .isFalse();
        assertThat(contract(Side.CONSUMER, EstablishmentStatus.CREATED, null).acceptsVerification())
                .isFalse();
    }

    @Test
    void recordsTheLastRequest() {
        UsageContract c = contract(Side.CONSUMER, EstablishmentStatus.FINALIZED, null);
        Instant when = Instant.parse("2026-02-01T10:00:00Z");
        c.recordRequest(LifecycleAction.REQUEST_REVOCATION, "why", RequestedBy.COUNTERPARTY, when);
        assertThat(c.lastRequestAction).isEqualTo(LifecycleAction.REQUEST_REVOCATION);
        assertThat(c.lastRequestReason).isEqualTo("why");
        assertThat(c.lastRequestBy).isEqualTo(RequestedBy.COUNTERPARTY);
        assertThat(c.lastRequestDate).isEqualTo(when);
    }
}
