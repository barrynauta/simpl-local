package eu.europa.ec.simpl.offboarding.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ForcedOffboardingRequestListResponseTest {

    @Test
    void exposesItems() {
        ForcedOffboardingRequestResponse item = new ForcedOffboardingRequestResponse(
                java.util.UUID.randomUUID(),
                java.util.UUID.randomUUID(),
                eu.europa.ec.simpl.offboarding.domain.ForcedRequestState.PENDING,
                "reason",
                null,
                "requester",
                java.time.Instant.now(),
                java.time.Instant.now(),
                null,
                null,
                null);
        ForcedOffboardingRequestListResponse response = new ForcedOffboardingRequestListResponse(List.of(item));
        assertThat(response.items()).containsExactly(item);
    }

    @Test
    void itemsMayBeEmpty() {
        ForcedOffboardingRequestListResponse response = new ForcedOffboardingRequestListResponse(List.of());
        assertThat(response.items()).isEmpty();
    }
}
