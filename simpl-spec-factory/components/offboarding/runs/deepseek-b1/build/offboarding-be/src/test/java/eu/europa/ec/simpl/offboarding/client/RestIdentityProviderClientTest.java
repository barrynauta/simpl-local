package eu.europa.ec.simpl.offboarding.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.CredentialRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantStatusRecord;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RestIdentityProviderClientTest {

    private WireMockServer server;
    private RestIdentityProviderClient client;

    @BeforeEach
    void setUp() {
        server = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        server.start();
        OffboardingProperties props = new OffboardingProperties();
        props.setCallTimeout(Duration.ofSeconds(2));
        props.setRetryWaits(List.of(Duration.ZERO));
        props.setIdpBaseUrl(server.baseUrl());
        NeighbourHttpClient http =
                new NeighbourHttpClient(props, new RequestContext(), new ObjectMapper().findAndRegisterModules());
        TokenService tokens = mock(TokenService.class);
        when(tokens.serviceToken("participant:read")).thenReturn("service-token");
        when(tokens.serviceToken("participant:offboard")).thenReturn("service-token");
        when(tokens.exchangedOperatorToken()).thenReturn("exchanged-token");
        client = new RestIdentityProviderClient(http, props, tokens);
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void readsTheParticipantFromTheRightPath() {
        UUID id = UUID.randomUUID();
        server.stubFor(get(urlEqualTo("/participants/" + id))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"id\":\"" + id + "\",\"organization\":\"Acme\"}")));
        Optional<ParticipantRecord> result = client.getParticipant(id);
        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(id);
        assertThat(result.get().organization()).isEqualTo("Acme");
        server.verify(getRequestedFor(urlEqualTo("/participants/" + id)));
    }

    @Test
    void readsTheParticipantStatusFromTheRightPath() {
        UUID id = UUID.randomUUID();
        server.stubFor(get(urlEqualTo("/participants/" + id + "/status"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"id\":\"" + id + "\",\"status\":\"OFFBOARDING\"}")));
        Optional<ParticipantStatusRecord> result = client.getParticipantStatus(id);
        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(ParticipantStatus.OFFBOARDING);
        server.verify(getRequestedFor(urlEqualTo("/participants/" + id + "/status")));
    }

    @Test
    void updatesTheParticipantStatus() {
        UUID id = UUID.randomUUID();
        server.stubFor(put(urlEqualTo("/participants/" + id + "/status"))
                .willReturn(aResponse().withStatus(200)));
        client.updateParticipantStatus(id, "OFFBOARDED");
        server.verify(putRequestedFor(urlEqualTo("/participants/" + id + "/status"))
                .withRequestBody(containing("\"status\":\"OFFBOARDED\"")));
    }

    @Test
    void listsTheCredentialsFromTheRightPath() {
        UUID id = UUID.randomUUID();
        server.stubFor(get(urlPathEqualTo("/participants/" + id + "/credentials"))
                .withQueryParam("status", equalTo("ACTIVE"))
                .withQueryParam("page", equalTo("0"))
                .withQueryParam("pageSize", equalTo("10"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"items\":[{\"credentialId\":\"c1\",\"status\":\"ACTIVE\"}]}")));
        List<CredentialRecord> result = client.listCredentials(id, "ACTIVE", 0, 10);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).credentialId()).isEqualTo("c1");
    }

    @Test
    void returnsAnEmptyListWhenThereAreNoCredentials() {
        UUID id = UUID.randomUUID();
        server.stubFor(get(urlPathEqualTo("/participants/" + id + "/credentials"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{}")));
        assertThat(client.listCredentials(id, "ACTIVE", 0, 10)).isEmpty();
    }

    @Test
    void readsTheCredentialStatusFromTheRightPath() {
        server.stubFor(get(urlEqualTo("/credentials/c1"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"credentialId\":\"c1\",\"status\":\"SUSPENDED\"}")));
        assertThat(client.getCredentialStatus("c1")).contains("SUSPENDED");
        server.verify(getRequestedFor(urlEqualTo("/credentials/c1")));
    }

    @Test
    void updatesACredentialAndReturnsTrue() {
        server.stubFor(
                patch(urlEqualTo("/credentials/c1")).willReturn(aResponse().withStatus(200)));
        assertThat(client.updateCredential("c1", "REVOKED", "offboarding")).isTrue();
        server.verify(
                patchRequestedFor(urlEqualTo("/credentials/c1")).withRequestBody(containing("\"status\":\"REVOKED\"")));
    }

    @Test
    void a503BecomesANeighbourCallException() {
        UUID id = UUID.randomUUID();
        server.stubFor(
                get(urlEqualTo("/participants/" + id)).willReturn(aResponse().withStatus(503)));
        assertThatThrownBy(() -> client.getParticipant(id))
                .isInstanceOf(NeighbourCallException.class)
                .satisfies(
                        e -> assertThat(((NeighbourCallException) e).status()).isEqualTo(503));
    }
}
