package eu.europa.ec.simpl.onboarding.support;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Full application against a real PostgreSQL (Testcontainers) and WireMock for every dependency. One container and
 * one context are shared by all subclasses.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTest {

    public static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("onboarding")
            .withUsername("onboarding")
            .withPassword("test");

    public static final WireMockServer WIREMOCK =
            new WireMockServer(WireMockConfiguration.options().dynamicPort());

    public static final byte[] PDF = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n".getBytes();
    public static final UUID CONSUMER = UUID.fromString("6a1d8f3e-6c1e-4c9a-9a71-0c1f6e5b0001");
    public static final UUID DATA_PROVIDER = UUID.fromString("6a1d8f3e-6c1e-4c9a-9a71-0c1f6e5b0002");
    public static final UUID INFRA_PROVIDER = UUID.fromString("6a1d8f3e-6c1e-4c9a-9a71-0c1f6e5b0003");
    public static final UUID APP_PROVIDER = UUID.fromString("6a1d8f3e-6c1e-4c9a-9a71-0c1f6e5b0004");
    public static final UUID PDF_MIME = UUID.fromString("4c3f0b5a-8e3a-4ebc-9c93-2e3b8a7d0001");

    static {
        POSTGRES.start();
        WIREMOCK.start();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        String base = "http://localhost:" + WIREMOCK.port();
        r.add("onboarding.dependencies.identity-provider-url", () -> base);
        r.add("onboarding.dependencies.security-attributes-provider-url", () -> base);
        r.add("onboarding.dependencies.eidas-userinfo-url", () -> base + "/eidas/userinfo");
        r.add("onboarding.dependencies.validator-read-timeout", () -> "PT2S");
        r.add("onboarding.keycloak.url", () -> base);
        r.add("onboarding.keycloak.service-client-secret", () -> "secret");
        r.add("onboarding.keycloak.notary-client-id", () -> "test-client");
        r.add("onboarding.keycloak.notary-client-secret", () -> "secret");
        r.add("onboarding.notification.apprise-url", () -> base + "/notify/");
        r.add("onboarding.notification.backoff", () -> "PT0.01S");
        r.add("onboarding.eidas-enabled", () -> "true");
        r.add("onboarding.expiry-hour-length", () -> "PT1S");
        r.add("onboarding.job-page-size", () -> "5");
        r.add("onboarding.cors-allowed-origins", () -> "http://localhost:4633");
        r.add("onboarding.job-initial-delay", () -> "PT1H");
        for (String job : new String[] {"expiry", "stuck", "retention", "account-deletion"}) {
            r.add("onboarding." + job + "-job-interval", () -> "PT1H");
        }
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JsonMapper json;

    @BeforeEach
    void resetStubs() {
        WIREMOCK.resetAll();
        defaultStubs();
    }

    public static void defaultStubs() {
        WIREMOCK.stubFor(post(urlPathMatching("/realms/.*/protocol/openid-connect/token"))
                .willReturn(okJson("{\"access_token\":\"svc-token\",\"expires_in\":300}")));
        WIREMOCK.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(
                        urlPathMatching("/admin/realms/authority/roles/NOTARY/users"))
                .willReturn(okJson("[{\"username\":\"notary1\",\"email\":\"notary1@example.org\"}]")));
        WIREMOCK.stubFor(any(urlPathMatching("/admin/realms/onboarding/users/.*"))
                .willReturn(aResponse().withStatus(204)));
        WIREMOCK.stubFor(post(urlPathEqualTo("/notify/")).willReturn(aResponse().withStatus(200)));
        WIREMOCK.stubFor(post(urlPathEqualTo("/tier1/v2/participants"))
                .willReturn(aResponse()
                        .withStatus(201)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"id\":\"" + UUID.randomUUID() + "\"}")));
        WIREMOCK.stubFor(put(urlPathMatching("/tier1/v2/participants/.*/identityAttributes"))
                .willReturn(aResponse().withStatus(204)));
        WIREMOCK.stubFor(
                com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/tier1/v2/identityAttributes"))
                        .willReturn(okJson("{\"items\":[{\"code\":\"CODE_A\"},{\"code\":\"CODE_B\"}]}")));
        WIREMOCK.stubFor(post(urlPathMatching("/validator/v1/validate"))
                .willReturn(aResponse().withStatus(204)));
        WIREMOCK.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/eidas/userinfo"))
                .willReturn(okJson(
                        "{\"smssp_response\":{\"attributes\":[{\"friendlyName\":\"PersonIdentifier\",\"values\":[\"IT/1\"]},"
                                + "{\"friendlyName\":\"CountryOfResidence\",\"values\":[\"IT\",\"FR\"]},"
                                + "{\"name\":\"http://eidas.europa.eu/attributes/naturalperson/CurrentFamilyName\",\"value\":\"Rossi\"},"
                                + "{\"friendlyName\":\"NotInCatalogue\",\"values\":[\"x\"]}]}}")));
        WIREMOCK.stubFor(any(anyUrl()).atPriority(10).willReturn(aResponse().withStatus(404)));
    }

    protected String validatorUri() {
        return "http://localhost:" + WIREMOCK.port() + "/validator";
    }

    // ---------- HTTP helpers ----------

    protected MvcResult call(HttpMethod method, String path, String token, Object body, int expected) throws Exception {
        MockHttpServletRequestBuilder b = request(method, path);
        if (token != null) {
            b.header("Authorization", Tokens.bearer(token));
        }
        if (body != null) {
            b.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String s ? s : json.writeValueAsString(body));
        }
        MvcResult r = mvc.perform(b).andReturn();
        org.assertj.core.api.Assertions.assertThat(r.getResponse().getStatus())
                .as("%s %s answered %s", method, path, r.getResponse().getContentAsString())
                .isEqualTo(expected);
        return r;
    }

    protected JsonNode callJson(HttpMethod method, String path, String token, Object body, int expected)
            throws Exception {
        MvcResult r = call(method, path, token, body, expected);
        String s = r.getResponse().getContentAsString();
        return s.isEmpty() ? null : json.readTree(s);
    }

    protected JsonNode get(String path, String token) throws Exception {
        return callJson(HttpMethod.GET, path, token, null, 200);
    }

    // ---------- fixtures ----------

    protected static Map<String, Object> doc(String name, boolean mandatory, String type) {
        var m = new java.util.LinkedHashMap<String, Object>();
        m.put("name", name);
        m.put("description", name + " description");
        m.put("mandatory", mandatory);
        m.put("mimeType", Map.of("id", PDF_MIME.toString()));
        if (type != null) {
            m.put("type", type);
        }
        return m;
    }

    protected static Map<String, Object> templateBody(UUID participantType, Object... docs) {
        var m = new java.util.LinkedHashMap<String, Object>();
        m.put("participantType", Map.of("id", participantType.toString()));
        m.put("description", "Template");
        m.put("documentTemplates", java.util.List.of(docs));
        m.put("identityAttributes", java.util.List.of(Map.of("code", "CODE_A")));
        m.put("expirationTimeframe", 1000);
        m.put("expirationTimeframeTimeUnit", "DAY");
        m.put("applicationInstructions", "Read me");
        return m;
    }

    /** Makes sure a template exists for the type, replacing any earlier one that has no requests. */
    protected JsonNode ensureTemplate(UUID participantType, Object... docs) throws Exception {
        for (JsonNode t : get("/v1/onboardingProcedureTemplates", Tokens.manager())) {
            if (t.get("participantType").get("id").asString().equals(participantType.toString())) {
                return callJson(
                        HttpMethod.PUT,
                        "/v1/onboardingProcedureTemplates/" + t.get("id").asString(),
                        Tokens.manager(),
                        templateBodyKeeping(t, participantType, docs),
                        200);
            }
        }
        return callJson(
                HttpMethod.POST,
                "/v1/onboardingProcedureTemplates",
                Tokens.manager(),
                templateBody(participantType, docs),
                201);
    }

    private static Map<String, Object> templateBodyKeeping(JsonNode existing, UUID type, Object... docs) {
        var body = templateBody(type, docs);
        var list = new java.util.ArrayList<Object>();
        int i = 0;
        for (Object d : docs) {
            @SuppressWarnings("unchecked")
            var m = new java.util.LinkedHashMap<String, Object>((Map<String, Object>) d);
            if (i < existing.get("documentTemplates").size()) {
                JsonNode old = existing.get("documentTemplates").get(i);
                if (old.get("type").asString().equals(m.getOrDefault("type", "UPLOAD"))) {
                    m.put("id", old.get("id").asString());
                }
            }
            list.add(m);
            i++;
        }
        body.put("documentTemplates", list);
        return body;
    }

    protected JsonNode createRequest(String applicantToken, UUID participantType, String organization)
            throws Exception {
        return callJson(
                HttpMethod.POST,
                "/tier1/v2/onboardingRequests",
                applicantToken,
                Map.of(
                        "organization",
                        organization,
                        "contactEmail",
                        "contact@example.org",
                        "participantType",
                        Map.of("id", participantType.toString())),
                201);
    }

    protected JsonNode upload(String token, String requestId, String documentId, byte[] content, int expected)
            throws Exception {
        return callJson(
                HttpMethod.PATCH,
                "/v1/onboardingRequests/" + requestId + "/documents",
                token,
                Map.of(
                        "id",
                        documentId,
                        "filename",
                        "file.pdf",
                        "content",
                        Base64.getEncoder().encodeToString(content)),
                expected);
    }

    protected static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
