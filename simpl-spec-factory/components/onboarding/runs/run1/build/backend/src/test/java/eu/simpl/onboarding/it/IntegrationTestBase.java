package eu.simpl.onboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Integration test base: the whole application with PostgreSQL in a container (Testcontainers), every HTTP dependency
 * (Keycloak admin API, Identity Provider, Security Attributes Provider, Users and Roles, Tier 1 authentication
 * provider, validation service) on an in-process WireMock, mail captured by a mocked sender, and tokens built by the
 * Spring Security test support (the JWT decoder itself is covered by the stack smoke test).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
abstract class IntegrationTestBase {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    static final WireMockServer STUBS =
            new WireMockServer(WireMockConfiguration.options().dynamicPort());

    static {
        POSTGRES.start();
        STUBS.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        String base = STUBS.baseUrl();
        r.add("onboarding.integrations.identity-provider-url", () -> base + "/idp");
        r.add("onboarding.integrations.security-attributes-provider-url", () -> base + "/sap");
        r.add("onboarding.integrations.users-roles-url", () -> base + "/usersroles");
        r.add("onboarding.integrations.tier1-auth-url", () -> base + "/t1auth");
        r.add("onboarding.integrations.keycloak-url", () -> base);
        r.add("onboarding.integrations.keycloak-client-secret", () -> "test-secret");
        r.add("onboarding.validation-allowed-hosts", () -> "localhost");
        r.add("onboarding.validation-target-overrides", () -> "localhost=" + base);
        r.add("onboarding.expiry-hour-length", () -> "PT1S");
        r.add("onboarding.expiry-job-interval", () -> "PT1S");
        r.add("onboarding.stuck-job-interval", () -> "PT1S");
        r.add("onboarding.retention-job-interval", () -> "PT1S");
        r.add("onboarding.retention-period", () -> "PT2S");
        r.add("onboarding.account-deletion-job-interval", () -> "PT1S");
        r.add("onboarding.evaluation-timeout", () -> "PT15M");
        r.add("onboarding.cors-allowed-origins", () -> "http://localhost:4633");
        r.add("onboarding.security.jwk-set-uri", () -> base + "/certs");
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JsonMapper json;

    @MockitoBean
    JavaMailSender mailSender;

    final List<MimeMessage> sentMail = java.util.Collections.synchronizedList(new ArrayList<>());

    static final String APPLICANT1_SUB = "11111111-0000-4000-8000-000000000001";
    static final String APPLICANT2_SUB = "11111111-0000-4000-8000-000000000002";

    @BeforeEach
    void baseStubs() {
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage((Session) null));
        org.mockito.Mockito.doAnswer(i -> {
                    sentMail.add(i.getArgument(0));
                    return null;
                })
                .when(mailSender)
                .send(any(MimeMessage.class));
        STUBS.resetAll();
        STUBS.stubFor(post(urlPathMatching("/realms/simpl/protocol/openid-connect/token"))
                .willReturn(okJson("{\"access_token\":\"admin-token\",\"expires_in\":300}")));
        STUBS.stubFor(get(urlPathMatching("/admin/realms/simpl/roles/[A-Z_0-9]+"))
                .willReturn(okJson("{\"id\":\"r1\",\"name\":\"APPLICANT\"}")));
        STUBS.stubFor(post(urlPathMatching("/admin/realms/simpl/users/.*/role-mappings/realm"))
                .willReturn(aResponse().withStatus(204)));
        STUBS.stubFor(get(urlPathMatching("/admin/realms/simpl/roles/NOTARY/users"))
                .willReturn(okJson("[{\"email\":\"notary1@example.org\"},{\"username\":\"nomail\"}]")));
        STUBS.stubFor(delete(urlPathMatching("/admin/realms/simpl/users/.*"))
                .willReturn(aResponse().withStatus(204)));
        STUBS.stubFor(post(urlPathEqualTo("/idp/participants"))
                .willReturn(aResponse()
                        .withStatus(201)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"participantId\":\"" + UUID.randomUUID() + "\"}")));
        STUBS.stubFor(delete(urlPathMatching("/idp/participants/.*"))
                .willReturn(aResponse().withStatus(204)));
        STUBS.stubFor(get(urlPathEqualTo("/sap/identityAttributes"))
                .willReturn(
                        okJson("[{\"code\":\"CONSUMER\"},{\"code\":\"DATA_PROVIDER\"},{\"code\":\"DATA_SEARCHER\"}]")));
        STUBS.stubFor(put(urlPathMatching("/sap/participants/.*/identityAttributes"))
                .willReturn(aResponse().withStatus(204)));
        STUBS.stubFor(get(urlPathEqualTo("/usersroles/roleRequests")).willReturn(okJson("[]")));
        STUBS.stubFor(get(urlPathMatching("/t1auth/eidas/.*"))
                .willReturn(okJson("{\"attributes\":[{\"friendlyName\":\"CurrentFamilyName\",\"value\":\"Tester\"},"
                        + "{\"friendlyName\":\"PersonIdentifier\",\"value\":\"BE/BE/1\"}]}")));
        STUBS.stubFor(post(urlPathMatching("/validation/ok.*"))
                .willReturn(okJson("{\"outcome\":\"SUCCESS\",\"remarks\":[]}")));
        STUBS.stubFor(post(urlPathMatching("/validation/reject.*"))
                .willReturn(okJson(
                        "{\"outcome\":\"REJECTED\",\"remarks\":[{\"code\":\"BAD\",\"message\":\"Not valid\"}]}")));
        STUBS.stubFor(post(urlPathMatching("/validation/fault.*"))
                .willReturn(aResponse().withStatus(500)));
        STUBS.stubFor(post(urlPathMatching("/validation/garbage.*")).willReturn(okJson("{\"nope\":1}")));
    }

    /** A caller identity for tests. */
    record User(String sub, String username, List<String> roles, String authProvider) {}

    static final User APPLICANT1 =
            new User(APPLICANT1_SUB, "applicant1", List.of("APPLICANT", "default-roles-simpl"), null);
    static final User APPLICANT2 = new User(APPLICANT2_SUB, "applicant2", List.of("APPLICANT"), null);
    static final User NOTARY = new User("22222222-0000-4000-8000-000000000001", "notary1", List.of("NOTARY"), null);
    static final User MANAGER = new User("33333333-0000-4000-8000-000000000001", "manager1", List.of("T2IAA_M"), null);
    static final User OTHER = new User("44444444-0000-4000-8000-000000000001", "other1", List.of("SD_PUBLISHER"), null);

    static User newUser(String name) {
        return new User(UUID.randomUUID().toString(), name, List.of(), null);
    }

    static User eidasUser(String name) {
        return new User(UUID.randomUUID().toString(), name, List.of("APPLICANT"), "EIDAS");
    }

    MockHttpServletRequestBuilder as(User user, MockHttpServletRequestBuilder builder) {
        if (user == null) {
            return builder;
        }
        return builder.with(jwt().jwt(j -> {
                    j.subject(user.sub())
                            .claim("preferred_username", user.username())
                            .claim("given_name", "Given " + user.username())
                            .claim("family_name", "Family")
                            .claim("email", user.username() + "@example.org")
                            .claim("realm_access", Map.of("roles", user.roles()));
                    if (user.authProvider() != null) {
                        j.claim("authProvider", user.authProvider());
                    }
                })
                .authorities(user.roles().stream()
                        .map(r -> (org.springframework.security.core.GrantedAuthority)
                                new SimpleGrantedAuthority("ROLE_" + r))
                        .toList()));
    }

    /** The answer of one call. */
    record Answer(int status, JsonNode body, String contentType, MvcResult raw) {
        String type() {
            return body == null || body.get("type") == null
                    ? null
                    : body.get("type").asString();
        }

        String text(String field) {
            return body.get(field) == null ? null : body.get(field).asString();
        }
    }

    Answer call(User user, HttpMethod method, String path, Object body) throws Exception {
        MockHttpServletRequestBuilder b = request(method, path).accept(MediaType.APPLICATION_JSON);
        if (body != null) {
            b.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String s ? s : json.writeValueAsString(body));
        }
        return perform(as(user, b));
    }

    Answer perform(MockHttpServletRequestBuilder builder) throws Exception {
        MvcResult result = mvc.perform(builder).andReturn();
        String content = result.getResponse().getContentAsString();
        String type = result.getResponse().getContentType();
        boolean isJson = type != null && type.contains("json");
        JsonNode node = content.isEmpty() || !isJson ? null : json.readTree(content);
        return new Answer(
                result.getResponse().getStatus(), node, result.getResponse().getContentType(), result);
    }

    Answer get_(User u, String path) throws Exception {
        return call(u, HttpMethod.GET, path, null);
    }

    Answer post_(User u, String path, Object body) throws Exception {
        return call(u, HttpMethod.POST, path, body);
    }

    static String problem(String type) {
        return "urn:problem-type:simpl:onboarding:" + type;
    }

    static String b64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    static final byte[] PDF = "%PDF-1.7 test".getBytes();

    // ---- fixtures ----

    String mimeTypeId(String value) throws Exception {
        Answer a = get_(MANAGER, "/v1/mimeTypes?page=0&size=100");
        for (JsonNode m : a.body().get("content")) {
            if (m.get("value").asString().equals(value)) {
                return m.get("id").asString();
            }
        }
        throw new IllegalStateException("no mime type " + value);
    }

    String participantTypeId(String value) throws Exception {
        for (JsonNode p : get_(MANAGER, "/v1/participantTypes").body()) {
            if (p.get("value").asString().equals(value)) {
                return p.get("id").asString();
            }
        }
        throw new IllegalStateException(value);
    }

    /** Deletes the template of a participant type if one exists, with every request that uses it. */
    void clearTemplate(String participantType) throws Exception {
        for (JsonNode t : get_(MANAGER, "/v1/onboardingProcedureTemplates").body()) {
            if (t.get("participantType").get("value").asString().equals(participantType)) {
                String id = t.get("id").asString();
                Answer del = call(MANAGER, HttpMethod.DELETE, "/v1/onboardingProcedureTemplates/" + id, null);
                if (del.status() == 409) {
                    purgeRequests();
                    call(MANAGER, HttpMethod.DELETE, "/v1/onboardingProcedureTemplates/" + id, null);
                }
            }
        }
    }

    @Autowired
    eu.simpl.onboarding.persistence.RequestRepository requests;

    void purgeRequests() {
        requests.deleteAll();
    }

    /** Creates a template with one mandatory upload (PDF) and one optional EIDAS document template. */
    JsonNode template(String participantType, List<Map<String, Object>> identityAttributes) throws Exception {
        clearTemplate(participantType);
        Map<String, Object> body = Map.of(
                "participantType",
                Map.of("id", participantTypeId(participantType)),
                "description",
                "Template " + participantType,
                "expirationTimeframe",
                1000,
                "expirationTimeframeTimeUnit",
                "HOUR",
                "applicationInstructions",
                "Upload the statutes",
                "identityAttributes",
                identityAttributes,
                "documentTemplates",
                List.of(
                        Map.of(
                                "name", "Statutes",
                                "description", "Statutes",
                                "mandatory", true,
                                "type", "UPLOAD",
                                "mimeType", Map.of("id", mimeTypeId("application/pdf"))),
                        Map.of(
                                "name", "eID",
                                "description", "eIDAS",
                                "mandatory", false,
                                "type", "EIDAS",
                                "mimeType", Map.of("id", mimeTypeId("application/json")))));
        Answer a = post_(MANAGER, "/v1/onboardingProcedureTemplates", body);
        if (a.status() != 201) {
            throw new IllegalStateException(a.body().toString());
        }
        return a.body();
    }

    String docTemplateId(JsonNode template, String name) {
        for (JsonNode d : template.get("documentTemplates")) {
            if (d.get("name").asString().equals(name)) {
                return d.get("id").asString();
            }
        }
        throw new IllegalStateException(name);
    }

    JsonNode createRequest(User user, String org, String participantType) throws Exception {
        Answer a = post_(
                user,
                "/tier1/v2/onboardingRequests",
                Map.of(
                        "organization",
                        org,
                        "contactEmail",
                        "contact@example.org",
                        "participantType",
                        Map.of("value", participantType)));
        if (a.status() != 201) {
            throw new IllegalStateException(a.status() + " " + a.body());
        }
        return a.body();
    }

    String documentId(JsonNode request, String templateName) {
        for (JsonNode d : request.get("documents")) {
            if (d.has("documentTemplate")
                    && d.get("documentTemplate").get("name").asString().equals(templateName)) {
                return d.get("id").asString();
            }
        }
        throw new IllegalStateException(templateName);
    }

    Answer upload(User user, String requestId, String documentId, byte[] content) throws Exception {
        return call(
                user,
                HttpMethod.PATCH,
                "/v1/onboardingRequests/" + requestId + "/documents",
                Map.of("id", documentId, "filename", "file.pdf", "content", b64(content)));
    }

    JsonNode awaitStatus(User user, String requestId, Predicate<String> done) throws Exception {
        JsonNode last = null;
        for (int i = 0; i < 100; i++) {
            last = get_(user, "/v1/onboardingRequests/" + requestId).body();
            if (last != null
                    && last.has("status")
                    && done.test(last.get("status").get("value").asString())) {
                return last;
            }
            Thread.sleep(100);
        }
        return last;
    }

    static String status(JsonNode request) {
        return request.get("status").get("value").asString();
    }

    static void anyStub() {
        STUBS.stubFor(any(anyUrl()).atPriority(10).willReturn(aResponse().withStatus(404)));
    }
}
