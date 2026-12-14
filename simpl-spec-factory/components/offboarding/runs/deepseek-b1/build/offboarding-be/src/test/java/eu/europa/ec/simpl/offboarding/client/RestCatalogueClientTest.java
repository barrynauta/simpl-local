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
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ActiveResourceDescriptionSummary;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RestCatalogueClientTest {

    private WireMockServer server;
    private RestCatalogueClient client;

    @BeforeEach
    void setUp() {
        server = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        server.start();
        OffboardingProperties props = new OffboardingProperties();
        props.setCallTimeout(Duration.ofSeconds(2));
        props.setRetryWaits(List.of(Duration.ZERO));
        props.setCatalogueBaseUrl(server.baseUrl());
        NeighbourHttpClient http =
                new NeighbourHttpClient(props, new RequestContext(), new ObjectMapper().findAndRegisterModules());
        TokenService tokens = mock(TokenService.class);
        when(tokens.serviceToken("resourceDescription:read")).thenReturn("service-token");
        client = new RestCatalogueClient(http, props, tokens);
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void readsTheActiveResourceDescriptionSummaryFromTheRightPath() {
        UUID id = UUID.randomUUID();
        server.stubFor(get(urlEqualTo("/participants/" + id + "/activeResourceDescriptionSummary"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"participantId\":\""
                                + id
                                + "\",\"active\":4,\"countedAt\":\"2026-12-11T10:00:00Z\"}")));
        ActiveResourceDescriptionSummary result = client.getActiveResourceDescriptionSummary(id);
        assertThat(result.participantId()).isEqualTo(id);
        assertThat(result.active()).isEqualTo(4);
        server.verify(getRequestedFor(urlEqualTo("/participants/" + id + "/activeResourceDescriptionSummary")));
    }

    @Test
    void a503BecomesANeighbourCallException() {
        UUID id = UUID.randomUUID();
        server.stubFor(get(urlEqualTo("/participants/" + id + "/activeResourceDescriptionSummary"))
                .willReturn(aResponse().withStatus(503)));
        assertThatThrownBy(() -> client.getActiveResourceDescriptionSummary(id))
                .isInstanceOf(NeighbourCallException.class)
                .satisfies(
                        e -> assertThat(((NeighbourCallException) e).status()).isEqualTo(503));
    }
}
