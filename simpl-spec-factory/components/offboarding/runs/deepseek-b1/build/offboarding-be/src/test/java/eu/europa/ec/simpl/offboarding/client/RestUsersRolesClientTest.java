package eu.europa.ec.simpl.offboarding.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.UserRecord;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RestUsersRolesClientTest {

    private WireMockServer server;
    private RequestContext ctx;
    private RestUsersRolesClient client;

    @BeforeEach
    void setUp() {
        server = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        server.start();
        OffboardingProperties props = new OffboardingProperties();
        props.setCallTimeout(Duration.ofSeconds(2));
        props.setRetryWaits(List.of(Duration.ZERO));
        props.setUsersRolesBaseUrl(server.baseUrl());
        ctx = new RequestContext();
        NeighbourHttpClient http = new NeighbourHttpClient(props, ctx, new ObjectMapper().findAndRegisterModules());
        TokenService tokens = mock(TokenService.class);
        when(tokens.serviceToken("user:disable")).thenReturn("service-token");
        client = new RestUsersRolesClient(http, props, ctx, tokens);
    }

    @AfterEach
    void tearDown() {
        ctx.clear();
        server.stop();
    }

    @Test
    void readsTheUserFromTheRightPathWithTheOperatorHeader() {
        UUID id = UUID.randomUUID();
        ctx.operatorId("op-42");
        server.stubFor(get(urlEqualTo("/users/" + id))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(
                                "{\"id\":\"" + id + "\",\"username\":\"bob\",\"enabled\":true,\"federated\":false}")));
        UserRecord result = client.getUserById(id);
        assertThat(result.id()).isEqualTo(id);
        assertThat(result.username()).isEqualTo("bob");
        server.verify(getRequestedFor(urlEqualTo("/users/" + id)).withHeader("X-Simpl-Operator-Id", equalTo("op-42")));
    }

    @Test
    void sendsAnEmptyOperatorIdWhenItIsNotSet() {
        UUID id = UUID.randomUUID();
        server.stubFor(get(urlEqualTo("/users/" + id))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{}")));
        client.getUserById(id);
        server.verify(getRequestedFor(urlEqualTo("/users/" + id)).withHeader("X-Simpl-Operator-Id", equalTo("")));
    }

    @Test
    void writesTheUserBackWithEnabledFalse() {
        UUID id = UUID.randomUUID();
        UserRecord user = new UserRecord(id, "bob", "Bob", "Builder", "bob@example.com", List.of("admin"), true, false);
        server.stubFor(put(urlEqualTo("/users/" + id)).willReturn(aResponse().withStatus(200)));
        client.updateUserById(id, user, false);
        server.verify(putRequestedFor(urlEqualTo("/users/" + id))
                .withHeader("X-Simpl-Operator-Id", equalTo(""))
                .withRequestBody(containing("\"enabled\":false")));
    }

    @Test
    void a503BecomesANeighbourCallException() {
        UUID id = UUID.randomUUID();
        server.stubFor(get(urlEqualTo("/users/" + id)).willReturn(aResponse().withStatus(503)));
        assertThatThrownBy(() -> client.getUserById(id))
                .isInstanceOf(NeighbourCallException.class)
                .satisfies(
                        e -> assertThat(((NeighbourCallException) e).status()).isEqualTo(503));
    }
}
