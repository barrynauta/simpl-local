package eu.simpl.onboarding.it;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import eu.simpl.onboarding.client.Clients;
import eu.simpl.onboarding.client.KeycloakAdmin;
import eu.simpl.onboarding.client.Notifier;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Integration tests: the whole application on a PostgreSQL 16 container (Testcontainers), called through
 * MockMvc with unsigned tokens, as the gateway forwards them. The outgoing clients are replaced by mocks.
 */
@SpringBootTest(properties = {
        "onboarding.expiry-hour-length=PT1S",
        "onboarding.expiry-job-interval=PT1S",
        "onboarding.stuck-job-interval=PT1S",
        "onboarding.evaluation-timeout=PT3S",
        "onboarding.account-deletion-job-interval=PT1S",
        "onboarding.retention-job-interval=PT1S",
        "onboarding.retention-period=PT2S",
        "onboarding.cors-allowed-origins=http://localhost:4633"
})
@AutoConfigureMockMvc
public abstract class IntegrationTestBase {

    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JsonMapper json;

    @MockitoBean
    protected Clients clients;

    @MockitoBean
    protected KeycloakAdmin keycloak;

    @MockitoBean
    protected Notifier notifier;

    protected static final String MANAGER = token("manager-" + UUID.randomUUID(), "manager1", List.of("T2IAA_M"), null);
    protected static final String NOTARY = token("notary-" + UUID.randomUUID(), "notary1", List.of("NOTARY"), null);

    protected static String token(String sub, String username, List<String> roles, String idp) {
        StringBuilder roleJson = new StringBuilder("[");
        for (int i = 0; i < roles.size(); i++) {
            roleJson.append(i == 0 ? "" : ",").append('"').append(roles.get(i)).append('"');
        }
        roleJson.append(']');
        String payload = "{\"sub\":\"" + sub + "\",\"preferred_username\":\"" + username
                + "\",\"given_name\":\"" + username + "\",\"family_name\":\"Test\",\"email\":\"" + username
                + "@example.org\",\"client-roles\":" + roleJson + (idp == null ? "" : ",\"idp\":\"" + idp + "\"")
                + "}";
        Base64.Encoder e = Base64.getUrlEncoder().withoutPadding();
        return e.encodeToString("{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8)) + "."
                + e.encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + ".x";
    }

    protected static String applicant(String name) {
        return token("applicant-" + name + "-" + UUID.randomUUID(), name, List.of("APPLICANT"), null);
    }

    /** A call: method, path, token (or null), JSON body (or null). */
    protected Answer call(HttpMethod method, String path, String token, String body) throws Exception {
        MockHttpServletRequestBuilder b = request(method, path).accept(MediaType.APPLICATION_JSON,
                MediaType.APPLICATION_PROBLEM_JSON);
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            b.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        MvcResult r = mvc.perform(b).andReturn();
        String text = r.getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode node = text.isBlank() ? null : json.readTree(text);
        return new Answer(r.getResponse().getStatus(), node, r.getResponse().getContentType());
    }

    protected Answer get(String path, String token) throws Exception {
        return call(HttpMethod.GET, path, token, null);
    }

    protected Answer post(String path, String token, String body) throws Exception {
        return call(HttpMethod.POST, path, token, body);
    }

    protected Answer put(String path, String token, String body) throws Exception {
        return call(HttpMethod.PUT, path, token, body);
    }

    protected Answer patch(String path, String token, String body) throws Exception {
        return call(HttpMethod.PATCH, path, token, body);
    }

    protected Answer delete(String path, String token) throws Exception {
        return call(HttpMethod.DELETE, path, token, null);
    }

    public record Answer(int status, JsonNode body, String contentType) {
        public String text(String field) {
            JsonNode n = body == null ? null : body.get(field);
            return n == null || n.isNull() ? null : n.asString();
        }

        public String type() {
            return text("type");
        }

        public String detail() {
            return text("detail");
        }
    }

    /** Polls until the request satisfies the condition, at most 15 s. */
    protected JsonNode waitFor(String requestId, String token, Predicate<JsonNode> condition) throws Exception {
        JsonNode last = null;
        for (int i = 0; i < 150; i++) {
            last = get("/v1/onboardingRequests/" + requestId, token).body();
            if (last != null && condition.test(last)) {
                return last;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Condition not reached; last answer " + last);
    }

    protected static String status(JsonNode request) {
        return request.get("status").get("value").asString();
    }

    // ---------- fixtures ----------

    protected String mimeType(String value) throws Exception {
        Answer list = get("/v1/mimeTypes?size=100", MANAGER);
        for (JsonNode m : list.body().get("content")) {
            if (m.get("value").asString().equals(value)) {
                return m.get("id").asString();
            }
        }
        Answer a = post("/v1/mimeTypes", MANAGER, "{\"value\":\"" + value + "\",\"description\":\"" + value + "\"}");
        if (a.status() != 201) {
            throw new AssertionError("MIME type not created: " + a);
        }
        return a.text("id");
    }

    protected String participantTypeId(String value) throws Exception {
        for (JsonNode p : get("/v1/participantTypes", null).body()) {
            if (p.get("value").asString().equals(value)) {
                return p.get("id").asString();
            }
        }
        throw new AssertionError("no participant type " + value);
    }

    /** Deletes any template of the type (and its requests), then creates a fresh one. */
    protected JsonNode freshTemplate(String participantType, String documentTemplatesJson, long timeframe,
                                     String unit) throws Exception {
        String ptId = participantTypeId(participantType);
        for (JsonNode t : get("/v1/onboardingProcedureTemplates", MANAGER).body()) {
            if (t.get("participantType").get("id").asString().equals(ptId)) {
                clearRequestsOfTemplate(t.get("id").asString());
                Answer d = delete("/v1/onboardingProcedureTemplates/" + t.get("id").asString(), MANAGER);
                if (d.status() != 204) {
                    throw new AssertionError("template not deleted: " + d);
                }
            }
        }
        String body = """
                {"participantType":{"id":"%s"},"description":"Test template","documentTemplates":%s,
                 "identityAttributes":[{"code":"%s"}],"expirationTimeframe":%d,
                 "expirationTimeframeTimeUnit":"%s","applicationInstructions":"Read me"}"""
                .formatted(ptId, documentTemplatesJson, participantType, timeframe, unit);
        Answer a = post("/v1/onboardingProcedureTemplates", MANAGER, body);
        if (a.status() != 201) {
            throw new AssertionError("template not created: " + a);
        }
        return a.body();
    }

    @Autowired
    private eu.simpl.onboarding.domain.OnboardingRequestRepository requestRepository;

    @Autowired
    private eu.simpl.onboarding.service.RequestService requestService;

    @Autowired
    private org.springframework.transaction.PlatformTransactionManager tm;

    private void clearRequestsOfTemplate(String templateId) {
        new org.springframework.transaction.support.TransactionTemplate(tm).executeWithoutResult(s ->
                requestRepository.findAll().stream().filter(r -> r.templateId.toString().equals(templateId))
                        .forEach(r -> requestService.purge(r, null)));
    }

    protected String pdfDocTemplate(String name, boolean mandatory) throws Exception {
        return "{\"name\":\"" + name + "\",\"description\":\"" + name + "\",\"mandatory\":" + mandatory
                + ",\"mimeType\":{\"id\":\"" + mimeType("application/pdf") + "\"}}";
    }

    protected static final String PDF_BASE64 = Base64.getEncoder().encodeToString(
            "%PDF-1.4\n1 0 obj << /Type /Catalog >> endobj\ntrailer << /Root 1 0 R >>\n%%EOF\n"
                    .getBytes(StandardCharsets.US_ASCII));

    protected JsonNode createRequest(String applicantToken, String participantType, String organization)
            throws Exception {
        Answer a = post("/tier1/v2/onboardingRequests", applicantToken, """
                {"participantType":{"value":"%s"},"organization":"%s","contactEmail":"contact@example.org"}"""
                .formatted(participantType, organization));
        if (a.status() != 201) {
            throw new AssertionError("request not created: " + a);
        }
        return a.body();
    }

    protected Answer upload(String applicantToken, JsonNode request, int documentIndex, String base64)
            throws Exception {
        String docId = request.get("documents").get(documentIndex).get("id").asString();
        return patch("/v1/onboardingRequests/" + request.get("id").asString() + "/documents", applicantToken,
                "{\"id\":\"" + docId + "\",\"filename\":\"file.pdf\",\"content\":\"" + base64 + "\"}");
    }
}
