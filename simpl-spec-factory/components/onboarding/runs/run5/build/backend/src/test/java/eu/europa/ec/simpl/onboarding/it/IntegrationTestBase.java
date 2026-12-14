package eu.europa.ec.simpl.onboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Shared Testcontainers PostgreSQL 16 and a WireMock server standing in for Keycloak, the Identity Provider, the
 * Security Attributes Provider, the validation service, the eIDAS user info and Apprise.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegrationTestBase {

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("onboarding")
            .withUsername("onboarding")
            .withPassword("onboarding");

    static final WireMockServer STUBS = new WireMockServer(options().dynamicPort());

    static {
        POSTGRES.start();
        STUBS.start();
        stubDefaults();
    }

    static void stubDefaults() {
        STUBS.stubFor(post(urlPathMatching("/realms/.*/protocol/openid-connect/token"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"access_token\":\"service-token\",\"expires_in\":300}")));
        STUBS.stubFor(get(urlPathEqualTo("/admin/realms/authority/roles/NOTARY/users"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("[{\"email\":\"notary1@example.org\",\"enabled\":true}]")));
        STUBS.stubFor(delete(urlPathMatching("/admin/realms/onboarding/users/.*"))
                .willReturn(aResponse().withStatus(204)));
        STUBS.stubFor(post(urlPathEqualTo("/notify/")).willReturn(aResponse().withStatus(200)));
        STUBS.stubFor(post(urlPathEqualTo("/tier1/v2/participants"))
                .willReturn(aResponse()
                        .withStatus(201)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"id\":\"6f1c1f9e-1111-4222-8333-944455556666\"}")));
        STUBS.stubFor(put(urlPathMatching("/tier1/v2/participants/.*/identityAttributes"))
                .willReturn(aResponse().withStatus(204)));
        STUBS.stubFor(get(urlPathEqualTo("/tier1/v2/identityAttributes"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"items\":[{\"code\":\"CONSUMER\"},{\"code\":\"RESEARCH\"}]}")));
        STUBS.stubFor(post(urlPathEqualTo("/validator/v1/validate"))
                .atPriority(5)
                .willReturn(aResponse().withStatus(204)));
        STUBS.stubFor(post(urlPathEqualTo("/validator/v1/validate"))
                .atPriority(1)
                .withRequestBody(matchingJsonPath(
                        "$.documentName", com.github.tomakehurst.wiremock.client.WireMock.containing("reject")))
                .willReturn(aResponse()
                        .withStatus(400)
                        .withHeader("Content-Type", "application/json")
                        .withBody(
                                "{\"errors\":[{\"code\":\"BAD\",\"documentName\":\"x\",\"message\":\"Not valid\"}]}")));
        STUBS.stubFor(post(urlPathEqualTo("/validator/v1/validate"))
                .atPriority(1)
                .withRequestBody(matchingJsonPath(
                        "$.documentName", com.github.tomakehurst.wiremock.client.WireMock.containing("fault")))
                .willReturn(aResponse().withStatus(500)));
        STUBS.stubFor(
                get(urlPathEqualTo("/eidas"))
                        .willReturn(
                                aResponse()
                                        .withHeader("Content-Type", "application/json")
                                        .withBody(
                                                "{\"smssp_response\":{\"attributes\":[{\"definition\":"
                                                        + "\"http://eidas.europa.eu/attributes/naturalperson/CurrentFamilyName\","
                                                        + "\"value\":[\"Tester\"]},{\"friendlyName\":\"LegalName\",\"value\":\"ACME Corp\"}]}}")));
        STUBS.stubFor(any(urlPathEqualTo("/unused")).willReturn(aResponse().withStatus(404)));
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        String stubs = "http://localhost:" + STUBS.port();
        r.add("onboarding.dependencies.keycloak-url", () -> stubs);
        r.add("onboarding.dependencies.identity-provider-url", () -> stubs);
        r.add("onboarding.dependencies.security-attributes-provider-url", () -> stubs);
        r.add("onboarding.dependencies.eidas-user-info-url", () -> stubs + "/eidas");
        r.add("onboarding.dependencies.service-account-client-secret", () -> "secret");
        r.add("onboarding.dependencies.authority-client-secret", () -> "secret");
        r.add("onboarding.notification.apprise-url", () -> stubs);
        r.add("onboarding.notification.backoff", () -> "PT0.01S");
        r.add("onboarding.max-document-bytes", () -> "4096");
        r.add("onboarding.expiry.job-interval", () -> "PT1S");
        r.add("onboarding.evaluation.stuck-job-interval", () -> "PT1S");
        r.add("onboarding.account-deletion-job-interval", () -> "PT1S");
    }

    static String stubsUrl() {
        return "http://localhost:" + STUBS.port();
    }
}
