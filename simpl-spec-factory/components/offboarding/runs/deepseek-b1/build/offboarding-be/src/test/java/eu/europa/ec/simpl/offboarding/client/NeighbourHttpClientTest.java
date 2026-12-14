package eu.europa.ec.simpl.offboarding.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ActiveContractSummary;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.client.RestClient;

class NeighbourHttpClientTest {

    private WireMockServer server;
    private OffboardingProperties props;
    private RequestContext ctx;
    private NeighbourHttpClient http;

    @BeforeEach
    void setUp() {
        server = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        server.start();
        props = new OffboardingProperties();
        props.setCallTimeout(Duration.ofSeconds(2));
        props.setRetryWaits(List.of(Duration.ZERO, Duration.ZERO));
        ctx = new RequestContext();
        http = new NeighbourHttpClient(props, ctx, new ObjectMapper().findAndRegisterModules());
    }

    @AfterEach
    void tearDown() {
        ctx.clear();
        server.stop();
    }

    @Test
    void deserialisesA200Body() {
        server.stubFor(get(urlEqualTo("/summary"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"agreements\":3,\"negotiations\":1,\"countedAt\":\"2026-12-11T10:00:00Z\"}")));
        RestClient client = http.client(server.baseUrl());
        ActiveContractSummary result =
                http.call(() -> client.get().uri("/summary").retrieve().body(ActiveContractSummary.class));
        assertThat(result.agreements()).isEqualTo(3);
        assertThat(result.negotiations()).isEqualTo(1);
        assertThat(result.countedAt()).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(ints = {502, 503, 504})
    void retriesTransientServerErrorsThenThrows(int status) {
        server.stubFor(get(urlEqualTo("/summary"))
                .willReturn(aResponse().withStatus(status).withBody("transient")));
        RestClient client = http.client(server.baseUrl());
        assertThatThrownBy(() ->
                        http.call(() -> client.get().uri("/summary").retrieve().body(ActiveContractSummary.class)))
                .isInstanceOf(NeighbourCallException.class)
                .satisfies(
                        e -> assertThat(((NeighbourCallException) e).status()).isEqualTo(status));
        server.verify(3, getRequestedFor(urlEqualTo("/summary")));
    }

    @Test
    void throwsImmediatelyOnA4xxResponse() {
        server.stubFor(get(urlEqualTo("/summary"))
                .willReturn(aResponse().withStatus(404).withBody("missing")));
        RestClient client = http.client(server.baseUrl());
        assertThatThrownBy(() ->
                        http.call(() -> client.get().uri("/summary").retrieve().body(ActiveContractSummary.class)))
                .isInstanceOf(NeighbourCallException.class)
                .satisfies(
                        e -> assertThat(((NeighbourCallException) e).status()).isEqualTo(404));
        server.verify(1, getRequestedFor(urlEqualTo("/summary")));
    }

    @Test
    void aConnectionFailureBecomesAStatusZeroExceptionAfterRetries() {
        WireMockServer dead =
                new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        dead.start();
        String deadUrl = dead.baseUrl();
        dead.stop();
        RestClient client = http.client(deadUrl);
        assertThatThrownBy(() ->
                        http.call(() -> client.get().uri("/summary").retrieve().body(ActiveContractSummary.class)))
                .isInstanceOf(NeighbourCallException.class)
                .satisfies(
                        e -> assertThat(((NeighbourCallException) e).status()).isZero());
    }

    @Test
    void addHeadersCopiesTheRequestContext() {
        ctx.correlationId("corr-1");
        ctx.traceparent("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
        ctx.tracestate("vendor=value");
        ctx.operatorToken("token-abc");
        server.stubFor(get(urlEqualTo("/headers")).willReturn(aResponse().withStatus(200)));
        RestClient client = http.client(server.baseUrl());
        RestClient.RequestHeadersSpec<?> spec = client.get().uri("/headers");
        http.addHeaders(spec);
        spec.retrieve().toBodilessEntity();
        server.verify(getRequestedFor(urlEqualTo("/headers"))
                .withHeader("X-Correlation-Id", equalTo("corr-1"))
                .withHeader("traceparent", equalTo("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"))
                .withHeader("tracestate", equalTo("vendor=value"))
                .withHeader("Authorization", equalTo("Bearer token-abc")));
    }

    @Test
    void addHeadersSetsNothingWhenTheContextIsEmpty() {
        server.stubFor(get(urlEqualTo("/headers")).willReturn(aResponse().withStatus(200)));
        RestClient client = http.client(server.baseUrl());
        RestClient.RequestHeadersSpec<?> spec = client.get().uri("/headers");
        http.addHeaders(spec);
        spec.retrieve().toBodilessEntity();
        server.verify(getRequestedFor(urlEqualTo("/headers"))
                .withoutHeader("Authorization")
                .withoutHeader("X-Correlation-Id")
                .withoutHeader("traceparent"));
    }
}
