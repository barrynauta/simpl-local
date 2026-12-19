package eu.simpl.contract.ui.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ContractOfferTest {

    private static final Instant CREATED = Instant.parse("2026-01-01T00:00:00Z");

    private static ContractOffer offer(OfferStatus status) {
        return new ContractOffer("neg-1", "<p>x</p>", "a".repeat(64), status, CREATED, CREATED);
    }

    @Test
    void timesOutAtTheLimitOnlyWhenCreated() {
        Duration timeout = Duration.ofSeconds(20);
        assertThat(offer(OfferStatus.CREATED).timedOut(CREATED.plusSeconds(19), timeout))
                .isFalse();
        assertThat(offer(OfferStatus.CREATED).timedOut(CREATED.plusSeconds(20), timeout))
                .isTrue();
        assertThat(offer(OfferStatus.CREATED).timedOut(CREATED.plusSeconds(21), timeout))
                .isTrue();
        assertThat(offer(OfferStatus.ACCEPTED).timedOut(CREATED.plusSeconds(60), timeout))
                .isFalse();
        assertThat(offer(OfferStatus.REJECTED).timedOut(CREATED.plusSeconds(60), timeout))
                .isFalse();
        assertThat(offer(OfferStatus.TERMINATED).timedOut(CREATED.plusSeconds(60), timeout))
                .isFalse();
    }

    @Test
    void managerOperations() {
        assertThat(ContractOffer.managerOperation(OfferStatus.ACCEPTED)).isEqualTo("accept");
        assertThat(ContractOffer.managerOperation(OfferStatus.REJECTED)).isEqualTo("reject");
    }
}
