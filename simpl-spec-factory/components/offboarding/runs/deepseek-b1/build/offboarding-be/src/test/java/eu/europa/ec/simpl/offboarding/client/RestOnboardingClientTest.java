package eu.europa.ec.simpl.offboarding.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.Tier1UsersResponse;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RestOnboardingClientTest {

    private WireMockServer server;
    private RestOnboardingClient client;

    @BeforeEach
    void setUp() {
        server = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        server.start();
        OffboardingProperties props = new OffboardingProperties();
        props.setCallTimeout(Duration.ofSeconds(2));
        props.setRetryWaits(List.of(Duration.ZERO));
        props.setOnboardingBaseUrl(server.baseUrl());
        NeighbourHttpClient http =
                new NeighbourHttpClient(props, new RequestContext(), new ObjectMapper().findAndRegisterModules());
        TokenService tokens = mock(TokenService.class);
        when(tokens.serviceToken("tier1Users:read")).thenReturn("service-token");
        client = new RestOnboardingClient(http, props, tokens);
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void readsTheTier1UsersFromTheRightPath() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        server.stubFor(get(urlEqualTo("/participants/" + id + "/tier1Users"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"participantId\":\""
                                + id
                                + "\",\"userIds\":[\""
                                + userId
                                + "\"],\"recordedBy\":\"someone\"}")));
        Tier1UsersResponse result = client.getParticipantTier1Users(id);
        assertThat(result.participantId()).isEqualTo(id);
        assertThat(result.userIds()).containsExactly(userId);
        assertThat(result.recordedBy()).isEqualTo("someone");
        server.verify(getRequestedFor(urlEqualTo("/participants/" + id + "/tier1Users")));
    }

    @Test
    void a503BecomesANeighbourCallException() {
        UUID id = UUID.randomUUID();
        server.stubFor(get(urlEqualTo("/participants/" + id + "/tier1Users"))
                .willReturn(aResponse().withStatus(503)));
        assertThatThrownBy(() -> client.getParticipantTier1Users(id))
                .isInstanceOf(NeighbourCallException.class)
                .satisfies(
                        e -> assertThat(((NeighbourCallException) e).status()).isEqualTo(503));
    }
}
