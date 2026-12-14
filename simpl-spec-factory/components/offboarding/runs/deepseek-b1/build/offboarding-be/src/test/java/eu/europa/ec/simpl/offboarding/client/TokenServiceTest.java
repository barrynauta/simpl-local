package eu.europa.ec.simpl.offboarding.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TokenServiceTest {

    private WireMockServer server;
    private TokenService tokens;
    private RequestContext ctx;

    @BeforeEach
    void setUp() {
        server = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        server.start();
        OffboardingProperties props = new OffboardingProperties();
        props.setCallTimeout(Duration.ofSeconds(2));
        props.setClientId("offboarding-be");
        props.setClientSecret("offboarding-be-secret");
        props.setTokenUrl(server.baseUrl() + "/token");
        ctx = new RequestContext();
        tokens = new TokenService(props, new ObjectMapper().findAndRegisterModules(), ctx);
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void obtainsAServiceTokenWithTheRequestedScope() {
        server.stubFor(post(urlEqualTo("/token"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"access_token\":\"svc-token\",\"expires_in\":300}")));

        String token = tokens.serviceToken("resourceDescription:read");

        assertThat(token).isEqualTo("svc-token");
        server.verify(postRequestedFor(urlEqualTo("/token"))
                .withRequestBody(containing("grant_type=client_credentials"))
                .withRequestBody(containing("client_id=offboarding-be"))
                .withRequestBody(containing("scope=resourceDescription%3Aread"))
                .withHeader("Content-Type", equalTo("application/x-www-form-urlencoded")));
    }

    @Test
    void cachesTheTokenWithinItsLifespan() {
        server.stubFor(post(urlEqualTo("/token"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"access_token\":\"svc-token\",\"expires_in\":300}")));

        assertThat(tokens.serviceToken("participant:read")).isEqualTo("svc-token");
        assertThat(tokens.serviceToken("participant:read")).isEqualTo("svc-token");

        server.verify(1, postRequestedFor(urlEqualTo("/token")));
    }

    @Test
    void exchangesTheOperatorTokenForTheIdentityProviderAudience() {
        ctx.operatorToken("operator-token");
        server.stubFor(post(urlEqualTo("/token"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"access_token\":\"exchanged-token\",\"expires_in\":300}")));

        String token = tokens.exchangedOperatorToken();

        assertThat(token).isEqualTo("exchanged-token");
        server.verify(postRequestedFor(urlEqualTo("/token"))
                .withRequestBody(containing("grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Atoken-exchange"))
                .withRequestBody(containing("subject_token=operator-token"))
                .withRequestBody(containing("audience=identity-provider")));
    }
}
