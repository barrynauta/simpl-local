package eu.europa.ec.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

class OperationResolverTest {

    private final OperationResolver resolver = new OperationResolver();

    private HttpServletRequest request(String method, String uri) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getMethod()).thenReturn(method);
        when(request.getRequestURI()).thenReturn(uri);
        return request;
    }

    @Test
    void resolvesConfirmation() {
        assertThat(resolver.resolve(request("POST", "/participants/p1/forcedOffboardingRequests/r1/confirmation")))
                .isEqualTo("confirmForcedOffboardingRequest");
    }

    @Test
    void resolvesCancellation() {
        assertThat(resolver.resolve(request("POST", "/participants/p1/forcedOffboardingRequests/r1/cancellation")))
                .isEqualTo("cancelForcedOffboardingRequest");
    }

    @Test
    void resolvesForcedRequestCreationOnPost() {
        assertThat(resolver.resolve(request("POST", "/participants/p1/forcedOffboardingRequests")))
                .isEqualTo("createForcedOffboardingRequest");
    }

    @Test
    void resolvesForcedRequestListingOnGet() {
        assertThat(resolver.resolve(request("GET", "/participants/p1/forcedOffboardingRequests")))
                .isEqualTo("listForcedOffboardingRequests");
    }

    @Test
    void resolvesOffboardingRead() {
        assertThat(resolver.resolve(request("GET", "/participants/p1/offboardings/a1")))
                .isEqualTo("getOffboarding");
    }

    @Test
    void resolvesOffboardingCreate() {
        assertThat(resolver.resolve(request("POST", "/participants/p1/offboardings")))
                .isEqualTo("offboardParticipant");
    }

    @Test
    void returnsNullForUnknownPath() {
        assertThat(resolver.resolve(request("GET", "/health"))).isNull();
    }
}
