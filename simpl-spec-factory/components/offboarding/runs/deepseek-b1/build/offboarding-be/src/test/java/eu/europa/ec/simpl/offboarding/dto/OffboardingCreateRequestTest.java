package eu.europa.ec.simpl.offboarding.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OffboardingCreateRequestTest {

    @Test
    void exposesReason() {
        OffboardingCreateRequest request = new OffboardingCreateRequest("a reason long enough for validation");
        assertThat(request.reason()).isEqualTo("a reason long enough for validation");
    }
}
