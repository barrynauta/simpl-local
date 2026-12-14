package eu.europa.ec.simpl.offboarding.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ForcedRequestSummaryResponseTest {

    @Test
    void exposesAllComponents() {
        UUID id = UUID.randomUUID();
        ForcedRequestSummaryResponse response =
                new ForcedRequestSummaryResponse(id, "requester", "confirmer", "reason");
        assertThat(response.id()).isEqualTo(id);
        assertThat(response.requestedBy()).isEqualTo("requester");
        assertThat(response.confirmedBy()).isEqualTo("confirmer");
        assertThat(response.reason()).isEqualTo("reason");
    }
}
