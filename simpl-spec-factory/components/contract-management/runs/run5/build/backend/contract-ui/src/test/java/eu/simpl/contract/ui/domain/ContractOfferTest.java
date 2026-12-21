package eu.simpl.contract.ui.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ContractOfferTest {

    static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Test
    void createdOffersAreOpenUntilTheTimeout() {
        ContractOffer o = ContractOffer.created("n", "<p>x</p>", "h", NOW);
        assertThat(o.status()).isEqualTo(OfferStatus.CREATED);
        assertThat(o.isOpen()).isTrue();
        assertThat(o.timedOut(NOW.plus(Duration.ofDays(7)).minusSeconds(1), Duration.ofDays(7)))
                .isFalse();
        assertThat(o.timedOut(NOW.plus(Duration.ofDays(7)), Duration.ofDays(7))).isTrue();
        ContractOffer accepted = o.withStatus(OfferStatus.ACCEPTED, NOW);
        assertThat(accepted.isOpen()).isFalse();
        assertThat(accepted.timedOut(NOW.plus(Duration.ofDays(30)), Duration.ofDays(7)))
                .isFalse();
    }

    @Test
    void decisionsMapToManagerOperations() {
        assertThat(OfferStatus.isDecision("ACCEPTED")).isTrue();
        assertThat(OfferStatus.isDecision("REJECTED")).isTrue();
        assertThat(OfferStatus.isDecision("CREATED")).isFalse();
        assertThat(OfferStatus.isDecision("TERMINATED")).isFalse();
        assertThat(OfferStatus.isDecision("accepted")).isFalse();
        assertThat(OfferStatus.ACCEPTED.managerOperation()).isEqualTo("accept");
        assertThat(OfferStatus.REJECTED.managerOperation()).isEqualTo("reject");
    }
}
