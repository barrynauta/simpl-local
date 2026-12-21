package eu.simpl.contract.ui.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ContractOfferTest {

    private static final Instant T0 = Instant.parse("2026-12-20T10:00:00Z");

    private static ContractOffer offer(OfferStatus status) {
        return new ContractOffer("c1", "<p>x</p>", "h", status, T0, T0, 0);
    }

    @Test
    void timedOutAtOrAfterTheTimeoutWhenStillCreated() {
        Duration timeout = Duration.ofDays(7);
        assertThat(offer(OfferStatus.CREATED).timedOut(T0.plus(timeout).minusSeconds(1), timeout))
                .isFalse();
        assertThat(offer(OfferStatus.CREATED).timedOut(T0.plus(timeout), timeout))
                .isTrue();
        assertThat(offer(OfferStatus.CREATED).timedOut(T0.plus(timeout).plusSeconds(1), timeout))
                .isTrue();
        assertThat(offer(OfferStatus.ACCEPTED).timedOut(T0.plus(timeout).plusSeconds(1), timeout))
                .isFalse();
        assertThat(offer(OfferStatus.REJECTED).timedOut(T0.plus(timeout), timeout))
                .isFalse();
        assertThat(offer(OfferStatus.TERMINATED).timedOut(T0.plus(timeout), timeout))
                .isFalse();
    }

    @Test
    void decisionsMapToManagerOperations() {
        assertThat(ContractOffer.managerOperation(OfferStatus.ACCEPTED)).isEqualTo("accept");
        assertThat(ContractOffer.managerOperation(OfferStatus.REJECTED)).isEqualTo("reject");
        assertThat(ContractOffer.managerOperation(OfferStatus.TERMINATED)).isEqualTo("reject");
        assertThatThrownBy(() -> ContractOffer.managerOperation(OfferStatus.CREATED))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
