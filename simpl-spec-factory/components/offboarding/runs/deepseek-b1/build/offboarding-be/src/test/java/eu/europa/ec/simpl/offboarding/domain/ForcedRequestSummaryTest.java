package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ForcedRequestSummaryTest {

    @Test
    void exposesAllComponents() {
        UUID id = UUID.randomUUID();
        ForcedRequestSummary summary = new ForcedRequestSummary(id, "requester", "confirmer", "reason");
        assertThat(summary.id()).isEqualTo(id);
        assertThat(summary.requestedBy()).isEqualTo("requester");
        assertThat(summary.confirmedBy()).isEqualTo("confirmer");
        assertThat(summary.reason()).isEqualTo("reason");
    }

    @Test
    void hasRecordValueSemantics() {
        UUID id = UUID.randomUUID();
        ForcedRequestSummary a = new ForcedRequestSummary(id, "requester", "confirmer", "reason");
        ForcedRequestSummary b = new ForcedRequestSummary(id, "requester", "confirmer", "reason");
        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
        assertThat(a.toString()).contains("requester", "confirmer");
    }
}
