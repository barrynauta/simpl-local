package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CredentialStatusTest {

    @Test
    void hasExactlyFourValuesInOrder() {
        assertThat(CredentialStatus.values())
                .containsExactly(
                        CredentialStatus.VALID,
                        CredentialStatus.SUSPENDED,
                        CredentialStatus.REVOKED,
                        CredentialStatus.EXPIRED);
    }

    @Test
    void valueOfRoundTripsEveryName() {
        for (CredentialStatus status : CredentialStatus.values()) {
            assertThat(status.name()).isNotBlank();
            assertThat(CredentialStatus.valueOf(status.name())).isSameAs(status);
        }
    }
}
