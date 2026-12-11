package eu.europa.ec.simpl.onboarding.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** OWA-API7: the validation URI of a rule is a client-given target, so it is restricted. */
class ValidatorTargetTest {

    private static ValidatorClient client(List<String> prefixes) {
        OnboardingProperties props = mock(OnboardingProperties.class);
        when(props.dependencies())
                .thenReturn(new OnboardingProperties.Dependencies(
                        "http://idp",
                        "http://sap",
                        "http://eidas",
                        Duration.ofSeconds(1),
                        Duration.ofSeconds(1),
                        Duration.ofSeconds(1),
                        prefixes));
        return new ValidatorClient(RestClient.builder(), props, mock(KeycloakClient.class));
    }

    @Test
    void onlyHttpTargetsInsideTheAllowList() {
        ValidatorClient open = client(null);
        assertThat(open.isAllowed("http://validator:8080/x")).isTrue();
        assertThat(open.isAllowed("https://validator.example.org")).isTrue();
        assertThat(open.isAllowed("ftp://validator/x")).isFalse();
        assertThat(open.isAllowed("file:///etc/passwd")).isFalse();
        assertThat(open.isAllowed("http://user:pw@validator/x")).isFalse();
        assertThat(open.isAllowed("not a uri")).isFalse();
        assertThat(open.isAllowed(null)).isFalse();

        ValidatorClient listed = client(List.of(" http://stubs:8080/ ", ""));
        assertThat(listed.isAllowed("http://stubs:8080/validator")).isTrue();
        assertThat(listed.isAllowed("http://169.254.169.254/latest")).isFalse();
    }

    @Test
    void aTargetOutsideTheListIsAFaultWithoutAnyCall() {
        var r = client(List.of("http://stubs:8080/")).validate("http://127.0.0.1:9/x", "Rule", "doc", new byte[] {1});
        assertThat(r.status()).isEqualTo(ExecutionStatus.FAULT);
        assertThat(r.remarks().get(0).message()).isEqualTo("The validation service address is not allowed");
    }
}
