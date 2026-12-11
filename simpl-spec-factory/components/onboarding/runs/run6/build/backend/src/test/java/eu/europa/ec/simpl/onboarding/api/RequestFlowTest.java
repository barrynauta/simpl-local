package eu.europa.ec.simpl.onboarding.api;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import eu.europa.ec.simpl.onboarding.support.IntegrationTest;
import eu.europa.ec.simpl.onboarding.support.Tokens;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

class RequestFlowTest extends IntegrationTest {

    private JsonNode template;

    @BeforeEach
    void template() throws Exception {
        template = ensureTemplate(CONSUMER, doc("Statute", true, "UPLOAD"), doc("Extra", false, "UPLOAD"));
        callJson(
                HttpMethod.PUT,
                "/v1/onboardingProcedureTemplates/" + template.get("id").asString() + "/validationRules",
                Tokens.manager(),
                Map.of("content", List.of()),
                200);
    }

    @Test
    void fullHappyPathWithManualApproval() throws Exception {
        String app = Tokens.applicant(unique("happy"));
        String org = unique("Org");
        JsonNode r = createRequest(app, CONSUMER, org);
        String id = r.get("id").asString();
        assertThat(r.get("status").get("value").asString()).isEqualTo("IN_PROGRESS");
        assertThat(r.get("status").get("label").asString()).isEqualTo("IN PROGRESS");
        assertThat(r.get("documents")).hasSize(2);
        assertThat(r.get("identityAttributes").get(0).get("code").asString()).isEqualTo("CODE_A");
        assertThat(r.get("onboardingTemplate").get("applicationInstructions").asString())
                .isEqualTo("Read me");
        assertThat(r.get("applicant").get("email").asString()).endsWith("@example.org");

        // submit without the mandatory document
        JsonNode p = callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null, 400);
        assertThat(p.get("detail").asString()).isEqualTo("Missing mandatory documents");
        assertThat(p.get("type").asString()).isEqualTo("urn:problem-type:simpl:badRequest");
        assertThat(p.get("instance").asString()).startsWith("urn:uuid:");

        String docId = r.get("documents").get(0).get("id").asString();
        JsonNode up = upload(app, id, docId, PDF, 200);
        assertThat(up.get("documents").get(0).get("hasContent").asBoolean()).isTrue();
        assertThat(up.get("documents").get(0).get("filesize").asLong()).isEqualTo(PDF.length);

        JsonNode d = get("/v1/onboardingRequests/" + id + "/documents/" + docId, app);
        assertThat(d.get("content").asString()).isNotEmpty();

        // comments: applicant in IN_PROGRESS, notary not yet
        JsonNode c = callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/comments",
                app,
                Map.of("content", "Hello\nline two"),
                200);
        assertThat(c.get("comments").get(0).get("author").asString()).startsWith("happy-");
        callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/comments",
                Tokens.notary(),
                Map.of("content", "too early"),
                409);

        JsonNode s = callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null, 200);
        assertThat(s.get("status").get("value").asString()).isEqualTo("IN_REVIEW");
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null, 400);

        // the applicant can no longer upload or comment
        upload(app, id, docId, PDF, 409);
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/comments", app, Map.of("content", "x"), 409);
        JsonNode nc = callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/comments",
                Tokens.notary(),
                Map.of("content", "review note"),
                200);
        // SIMPL-5152/AC6, REG-003: newest comment first
        assertThat(nc.get("comments").get(0).get("content").asString()).isEqualTo("review note");
        assertThat(nc.get("comments").get(1).get("content").asString()).isEqualTo("Hello\nline two");

        // identity attributes, checked against SAP
        callJson(
                HttpMethod.PUT,
                "/v1/onboardingRequests/" + id + "/identityAttributes",
                Tokens.notary(),
                List.of(Map.of("code", "CODE_B")),
                204);
        JsonNode bad = callJson(
                HttpMethod.PUT,
                "/v1/onboardingRequests/" + id + "/identityAttributes",
                Tokens.notary(),
                List.of(Map.of("code", "NOPE")),
                400);
        assertThat(bad.get("detail").asString()).contains("NOPE");
        assertThat(get("/v1/onboardingRequests/" + id + "/identityAttributes", Tokens.notary())
                        .get(0)
                        .get("code")
                        .asString())
                .isEqualTo("CODE_B");

        JsonNode a = callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/approve", Tokens.notary(), null, 200);
        assertThat(a.get("status").get("value").asString()).isEqualTo("APPROVED");
        assertThat(a.get("participantId")).isNotNull();
        WIREMOCK.verify(postRequestedFor(urlPathEqualTo("/tier1/v2/participants"))
                .withRequestBody(matchingJsonPath("$.participantType")));
        WIREMOCK.verify(putRequestedFor(urlPathMatching("/tier1/v2/participants/.*/identityAttributes")));
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> WIREMOCK.verify(postRequestedFor(urlPathEqualTo("/notify/"))));

        // credentialId in any status (D18), format checked
        callJson(HttpMethod.PATCH, "/v1/onboardingRequests/" + id, app, Map.of("credentialId", "nope"), 400);
        String cred = "9SfFoZ9o2a2sYr4JH3egfBvq2GEEYM5cAEAP7eiZCc8GqLTyon6Rb6WhwAFUcLRPwm";
        JsonNode u = callJson(HttpMethod.PATCH, "/v1/onboardingRequests/" + id, app, Map.of("credentialId", cred), 200);
        assertThat(u.get("credentialId").asString()).isEqualTo(cred);
        // applicant may not change the timeframe; empty body refused (REG-011)
        callJson(HttpMethod.PATCH, "/v1/onboardingRequests/" + id, app, Map.of("expirationTimeframe", 5), 400);
        callJson(HttpMethod.PATCH, "/v1/onboardingRequests/" + id, Tokens.notary(), Map.of(), 400);
        JsonNode t = callJson(
                HttpMethod.PATCH,
                "/v1/onboardingRequests/" + id,
                Tokens.notary(),
                Map.of("expirationTimeframe", 3, "expirationTimeframeTimeUnit", "HOUR"),
                200);
        assertThat(t.get("expirationTimeframeTimeUnit").asString()).isEqualTo("HOUR");
        callJson(
                HttpMethod.PATCH,
                "/v1/onboardingRequests/" + id,
                Tokens.notary(),
                Map.of("expirationTimeframe", 1001),
                400);

        // final status: attributes frozen, applicant cannot delete, notary can
        callJson(
                HttpMethod.PUT,
                "/v1/onboardingRequests/" + id + "/identityAttributes",
                Tokens.notary(),
                List.of(Map.of("code", "CODE_A")),
                409);
        JsonNode del = callJson(HttpMethod.DELETE, "/v1/onboardingRequests/" + id, app, null, 409);
        assertThat(del.get("detail").asString())
                .isEqualTo("Cannot delete onboarding request " + id + " in status APPROVED");
        callJson(HttpMethod.DELETE, "/v1/onboardingRequests/" + id, Tokens.notary(), null, 204);
        callJson(HttpMethod.GET, "/v1/onboardingRequests/" + id, Tokens.notary(), null, 404);
    }

    @Test
    void rejectionRevisionAndAdditionalDocuments() throws Exception {
        String app = Tokens.applicant(unique("rej"));
        JsonNode r = createRequest(app, CONSUMER, unique("Org"));
        String id = r.get("id").asString();
        upload(app, id, r.get("documents").get(0).get("id").asString(), PDF, 200);
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null, 200);

        // additional document
        callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents",
                Tokens.notary(),
                Map.of("description", "Extra proof"),
                400);
        callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents",
                Tokens.notary(),
                Map.of("description", "Extra proof", "mimeType", Map.of("id", "00000000-0000-0000-0000-000000000000")),
                400);
        JsonNode add = callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents",
                Tokens.notary(),
                Map.of("description", "Extra proof", "mimeType", Map.of("id", PDF_MIME.toString())),
                200);
        assertThat(add.get("documents")).hasSize(3);
        assertThat(add.get("documents").get(2).get("mandatory").asBoolean()).isTrue();

        JsonNode rev = callJson(
                HttpMethod.POST, "/v1/onboardingRequests/" + id + "/requestRevision", Tokens.notary(), null, 200);
        assertThat(rev.get("status").get("value").asString()).isEqualTo("IN_PROGRESS");
        callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents",
                Tokens.notary(),
                Map.of("description", "late", "mimeType", Map.of("id", PDF_MIME.toString())),
                409);
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null, 400);
        upload(app, id, add.get("documents").get(2).get("id").asString(), PDF, 200);
        // delete a document's content keeps the slot
        String extra = r.get("documents").get(1).get("id").asString();
        upload(app, id, extra, PDF, 200);
        callJson(HttpMethod.DELETE, "/v1/onboardingRequests/" + id + "/documents/" + extra, app, null, 204);
        callJson(
                HttpMethod.DELETE,
                "/v1/onboardingRequests/" + id + "/documents/00000000-0000-0000-0000-000000000001",
                app,
                null,
                404);
        assertThat(get("/v1/onboardingRequests/" + id, app)
                        .get("documents")
                        .get(1)
                        .get("hasContent")
                        .asBoolean())
                .isFalse();
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null, 200);

        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/reject", Tokens.notary(), Map.of(), 400);
        callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/reject",
                Tokens.notary(),
                Map.of("rejectionCause", "x".repeat(256)),
                400);
        JsonNode rej = callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/reject",
                Tokens.notary(),
                Map.of("rejectionCause", "Not eligible"),
                200);
        assertThat(rej.get("status").get("value").asString()).isEqualTo("REJECTED");
        assertThat(rej.get("rejectionCause").asString()).isEqualTo("Not eligible");
        // illegal moves answer 400 Operation not permitted
        JsonNode np =
                callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/approve", Tokens.notary(), null, 400);
        assertThat(np.get("detail").asString()).isEqualTo("Operation not permitted");
        assertThat(np.get("title").asString()).isEqualTo("Operation not permitted");
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/requestRevision", Tokens.notary(), null, 400);
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/evaluateFaultRules", Tokens.notary(), null, 400);
        callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/reject",
                Tokens.notary(),
                Map.of("rejectionCause", "again"),
                400);
    }

    @Test
    void uploadChecks() throws Exception {
        String app = Tokens.applicant(unique("upl"));
        JsonNode r = createRequest(app, CONSUMER, unique("Org"));
        String id = r.get("id").asString();
        String docId = r.get("documents").get(0).get("id").asString();
        JsonNode mismatch = upload(app, id, docId, "plain text, not a pdf".getBytes(), 400);
        assertThat(mismatch.get("detail").asString()).contains("does not match");
        upload(app, id, docId, new byte[0], 400);
        upload(app, id, "00000000-0000-0000-0000-000000000009", PDF, 400);
        callJson(
                HttpMethod.PATCH,
                "/v1/onboardingRequests/" + id + "/documents",
                app,
                Map.of("id", docId, "filename", "a.pdf", "content", "***not base64***"),
                400);
        callJson(
                HttpMethod.PATCH,
                "/v1/onboardingRequests/" + id + "/documents",
                app,
                Map.of("id", docId, "content", "AAAA"),
                400);
        byte[] big = new byte[10 * 1024 * 1024 + 1];
        System.arraycopy(PDF, 0, big, 0, PDF.length);
        JsonNode tooBig = upload(app, id, docId, big, 413);
        assertThat(tooBig.get("type").asString()).isEqualTo("urn:problem-type:simpl:payloadTooLarge");
        // another applicant sees nothing (D6)
        String other = Tokens.applicant(unique("other"));
        JsonNode nf = callJson(HttpMethod.GET, "/v1/onboardingRequests/" + id, other, null, 404);
        assertThat(nf.get("type").asString()).isEqualTo("urn:problem-type:simpl:notFound");
        upload(other, id, docId, PDF, 404);
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", other, null, 404);
        callJson(HttpMethod.DELETE, "/v1/onboardingRequests/" + id, other, null, 404);
        callJson(HttpMethod.GET, "/v1/onboardingRequests/" + id + "/documents/" + docId, Tokens.notary(), null, 200);
        callJson(
                HttpMethod.GET,
                "/v1/onboardingRequests/" + id + "/documents/00000000-0000-0000-0000-000000000009",
                Tokens.notary(),
                null,
                404);
    }

    @Test
    void createChecksAndDuplicates() throws Exception {
        String app = Tokens.applicant(unique("create"));
        String org = unique("Org");
        createRequest(app, CONSUMER, org);
        JsonNode dup = callJson(
                HttpMethod.POST,
                "/tier1/v2/onboardingRequests",
                app,
                Map.of(
                        "organization",
                        org.toUpperCase(),
                        "contactEmail",
                        "c@example.org",
                        "participantType",
                        Map.of("id", CONSUMER.toString())),
                409);
        assertThat(dup.get("detail").asString()).contains("same organisation name");
        callJson(HttpMethod.POST, "/tier1/v2/onboardingRequests", app, Map.of("contactEmail", "c@example.org"), 400);
        callJson(
                HttpMethod.POST,
                "/tier1/v2/onboardingRequests",
                app,
                Map.of(
                        "organization",
                        "A",
                        "contactEmail",
                        "not-an-email",
                        "participantType",
                        Map.of("id", CONSUMER.toString())),
                400);
        callJson(
                HttpMethod.POST,
                "/tier1/v2/onboardingRequests",
                app,
                Map.of("organization", "A", "contactEmail", "c@example.org"),
                400);
        callJson(
                HttpMethod.POST,
                "/tier1/v2/onboardingRequests",
                app,
                Map.of(
                        "organization",
                        "A",
                        "contactEmail",
                        "c@example.org",
                        "participantType",
                        Map.of("id", "00000000-0000-0000-0000-000000000000")),
                400);
        callJson(
                HttpMethod.POST,
                "/tier1/v2/onboardingRequests",
                app,
                Map.of(
                        "organization",
                        "A",
                        "contactEmail",
                        "c@example.org",
                        "onboardingProcedureTemplate",
                        Map.of("id", "00000000-0000-0000-0000-000000000000")),
                400);
        JsonNode byTemplate = callJson(
                HttpMethod.POST,
                "/tier1/v2/onboardingRequests",
                app,
                Map.of(
                        "organization",
                        unique("Org"),
                        "contactEmail",
                        "c@example.org",
                        "onboardingProcedureTemplate",
                        Map.of("id", template.get("id").asString())),
                201);
        assertThat(byTemplate.get("participantType").get("value").asString()).isEqualTo("CONSUMER");
        JsonNode byValue = callJson(
                HttpMethod.POST,
                "/tier1/v2/onboardingRequests",
                app,
                Map.of(
                        "organization",
                        unique("Org"),
                        "contactEmail",
                        "c@example.org",
                        "participantType",
                        Map.of("value", "CONSUMER")),
                201);
        assertThat(byValue.get("status").get("value").asString()).isEqualTo("IN_PROGRESS");
        callJson(HttpMethod.POST, "/tier1/v2/onboardingRequests", app, "not json", 400);
        callJson(HttpMethod.POST, "/tier1/v2/onboardingRequests", app, "null", 400);
    }

    @Test
    void listFiltersAndPaging() throws Exception {
        String user = unique("lister");
        String app = Tokens.applicant(user);
        String org = unique("Filtered");
        createRequest(app, CONSUMER, org);
        createRequest(app, CONSUMER, unique("Second"));
        JsonNode own = get("/v1/onboardingRequests?size=1&sort=creationTimestamp,desc", app);
        assertThat(own.get("page").get("totalElements").asLong()).isEqualTo(2);
        assertThat(own.get("content")).hasSize(1);
        JsonNode past = get("/v1/onboardingRequests?page=50", app);
        assertThat(past.get("content")).isEmpty();
        assertThat(past.get("empty").asBoolean()).isTrue();
        assertThat(past.get("page").get("totalElements").asLong()).isEqualTo(2);
        JsonNode byOrg =
                get("/v1/onboardingRequests?organization=" + org.substring(3).toLowerCase(), Tokens.notary());
        assertThat(byOrg.get("content")).hasSize(1);
        JsonNode byEmail = get(
                "/v1/onboardingRequests?email=" + user.toUpperCase() + "@EXAMPLE.ORG&status=IN_PROGRESS",
                Tokens.notary());
        assertThat(byEmail.get("page").get("totalElements").asLong()).isEqualTo(2);
        JsonNode byFilterPrefix = get(
                "/v1/onboardingRequests?filter.email=" + user + "@example.org"
                        + "&creationTimestampFrom=2000-01-23 04:56:07Z&updateTimestampTo=2999-01-01T00:00:00Z"
                        + "&lastStatusUpdateTimestampFrom=2000-01-01T00:00:00Z",
                Tokens.notary());
        assertThat(byFilterPrefix.get("page").get("totalElements").asLong()).isEqualTo(2);
        JsonNode clamp = get("/v1/onboardingRequests?size=500", Tokens.notary());
        assertThat(clamp.get("page").get("size").asLong()).isEqualTo(100);
        callJson(HttpMethod.GET, "/v1/onboardingRequests?status=WRONG", Tokens.notary(), null, 400);
        callJson(HttpMethod.GET, "/v1/onboardingRequests?sort=nope,asc", Tokens.notary(), null, 400);
        callJson(HttpMethod.GET, "/v1/onboardingRequests?sort=organization,sideways", Tokens.notary(), null, 400);
        callJson(HttpMethod.GET, "/v1/onboardingRequests?size=0", Tokens.notary(), null, 400);
        callJson(HttpMethod.GET, "/v1/onboardingRequests?page=-1", Tokens.notary(), null, 400);
        callJson(HttpMethod.GET, "/v1/onboardingRequests?page=abc", Tokens.notary(), null, 400);
        callJson(HttpMethod.GET, "/v1/onboardingRequests?creationTimestampFrom=yesterday", Tokens.notary(), null, 400);
        callJson(
                HttpMethod.GET, "/v1/onboardingRequests?sort=organization,asc&sort=status", Tokens.notary(), null, 200);
    }

    @Test
    void deleteRules() throws Exception {
        String app = Tokens.applicant(unique("del"));
        JsonNode r = createRequest(app, CONSUMER, unique("Org"));
        String id = r.get("id").asString();
        JsonNode forbidden = callJson(HttpMethod.DELETE, "/v1/onboardingRequests/" + id, Tokens.other(), null, 403);
        assertThat(forbidden.get("detail").asString())
                .isEqualTo("The user does not have the roles to perform the operation");
        callJson(HttpMethod.DELETE, "/v1/onboardingRequests/" + id, Tokens.notary(), null, 409);
        callJson(HttpMethod.DELETE, "/v1/onboardingRequests/" + id, app, null, 204);
        callJson(HttpMethod.DELETE, "/v1/onboardingRequests/" + id, app, null, 404);
    }

    @Test
    void approvalDependencyFailures() throws Exception {
        String app = Tokens.applicant(unique("dep"));
        JsonNode r = createRequest(app, CONSUMER, unique("Org"));
        String id = r.get("id").asString();
        upload(app, id, r.get("documents").get(0).get("id").asString(), PDF, 200);
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null, 200);
        WIREMOCK.stubFor(post(urlPathEqualTo("/tier1/v2/participants"))
                .atPriority(1)
                .willReturn(aResponse().withStatus(409)));
        JsonNode conflict =
                callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/approve", Tokens.notary(), null, 409);
        assertThat(conflict.get("detail").asString()).contains("Identity Provider");
        WIREMOCK.stubFor(post(urlPathEqualTo("/tier1/v2/participants"))
                .atPriority(1)
                .willReturn(
                        aResponse().withFault(com.github.tomakehurst.wiremock.http.Fault.CONNECTION_RESET_BY_PEER)));
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/approve", Tokens.notary(), null, 503);
        WIREMOCK.stubFor(
                com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/tier1/v2/identityAttributes"))
                        .atPriority(1)
                        .willReturn(aResponse().withStatus(500)));
        callJson(
                HttpMethod.PUT,
                "/v1/onboardingRequests/" + id + "/identityAttributes",
                Tokens.notary(),
                List.of(Map.of("code", "CODE_A")),
                500);
        assertThat(get("/v1/onboardingRequests/" + id, Tokens.notary())
                        .get("status")
                        .get("value")
                        .asString())
                .isEqualTo("IN_REVIEW");
    }

    @Test
    void userEndpoints() throws Exception {
        String user = unique("me");
        String app = Tokens.applicant(user);
        JsonNode s = get("/tier1/v2/user", app);
        assertThat(s.get("username").asString()).isEqualTo(user);
        assertThat(s.get("authProvider").asString()).isEqualTo("SIMPL_AUTH");
        assertThat(s.get("roles").get(0).asString()).isEqualTo("APPLICANT");
        assertThat(get("/tier1/v2/user", Tokens.eidasApplicant(user))
                        .get("authProvider")
                        .asString())
                .isEqualTo("EIDAS");
        assertThat(get("/v1/user/onboardingData", app).has("organizationName")).isFalse();
        String org = unique("Mine");
        createRequest(app, CONSUMER, org);
        assertThat(get("/v1/user/onboardingData", app).get("organizationName").asString())
                .isEqualTo(org);
        callJson(HttpMethod.DELETE, "/tier1/v2/user", app, null, 204);
        callJson(HttpMethod.DELETE, "/tier1/v2/user", app, null, 204);
    }

    @Test
    void authenticationAndErrors() throws Exception {
        // fuzzing finding: multipart without a boundary answers 400, not 500 (MockMvc does not parse multipart)
        var mp = new eu.europa.ec.simpl.onboarding.error.GlobalExceptionHandler()
                .handleMultipart(new org.springframework.web.multipart.MultipartException("no boundary"));
        assertThat(mp.getStatusCode().value()).isEqualTo(400);
        assertThat(mp.getBody().getType().toString()).isEqualTo("urn:problem-type:simpl:badRequest");

        JsonNode p = callJson(HttpMethod.GET, "/v1/onboardingRequests", null, null, 401);
        assertThat(p.get("type").asString()).isEqualTo("urn:problem-type:simpl:unauthorized");
        call(HttpMethod.GET, "/v1/onboardingRequests", "garbage", null, 401);
        callJson(HttpMethod.GET, "/v1/onboardingRequests/not-a-uuid", Tokens.notary(), null, 400);
        callJson(HttpMethod.GET, "/v1/nothing-here", Tokens.notary(), null, 404);
        call(HttpMethod.PUT, "/v1/onboardingRequests", Tokens.notary(), "{}", 405);
        get("/v1/participantTypes", null);
        assertThat(get("/v1/info/version", null).get("build").get("artifact").asString())
                .isNotEmpty();
        call(HttpMethod.GET, "/actuator/health", null, null, 200);
        assertThat(call(HttpMethod.GET, "/openapi/onboarding-v1.yaml", null, null, 200)
                        .getResponse()
                        .getContentType())
                .startsWith("application/yaml");
        call(HttpMethod.GET, "/openapi/onboarding-tier1-v2.yaml", null, null, 200);
        call(HttpMethod.GET, "/openapi/applicationinfo-v1.yaml", null, null, 200);
        assertThat(callJson(HttpMethod.GET, "/openapi/secret.yaml", null, null, 404)
                        .get("type")
                        .asString())
                .isEqualTo("urn:problem-type:simpl:notFound");
        call(HttpMethod.OPTIONS, "/v1/onboardingRequests", null, null, 200);
    }

    @Test
    void eidasFetchAndRead() throws Exception {
        JsonNode t = ensureTemplate(APP_PROVIDER, doc("Statute", false, "UPLOAD"), doc("eIDAS", true, "EIDAS"));
        String user = unique("eid");
        String app = Tokens.applicant(user);
        String eid = Tokens.eidasApplicant(user);
        JsonNode r = createRequest(eid, APP_PROVIDER, unique("Org"));
        String id = r.get("id").asString();
        String upload = r.get("documents").get(0).get("id").asString();
        String eidasDoc = r.get("documents").get(1).get("id").asString();
        assertThat(get("/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes", eid))
                .isEmpty();
        JsonNode wrong = callJson(
                HttpMethod.GET,
                "/v1/onboardingRequests/" + id + "/documents/" + upload + "/eidasAttributes",
                eid,
                null,
                400);
        assertThat(wrong.get("detail").asString())
                .isEqualTo("eIDAS attributes are available only on documents of type eIDAS");
        JsonNode fetchWrong = callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents/" + upload + "/eidasAttributes",
                eid,
                null,
                400);
        assertThat(fetchWrong.get("detail").asString())
                .isEqualTo("This operation is allowed only on a document of type eIDAS");
        JsonNode notEidas = callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes",
                app,
                null,
                409);
        assertThat(notEidas.get("detail").asString())
                .isEqualTo("Only users authenticated via eIDAS can upload this document");
        upload(eid, id, eidasDoc, PDF, 400);
        callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes",
                eid,
                null,
                204);
        JsonNode attrs = get("/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes", eid);
        assertThat(attrs).hasSize(3);
        assertThat(attrs.get(1).get("value").asString()).isEqualTo("IT");
        WIREMOCK.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/eidas/userinfo"))
                .atPriority(1)
                .willReturn(okJson("[1,2]")));
        callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes",
                eid,
                null,
                503);
        WIREMOCK.stubFor(
                com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/eidas/userinfo"))
                        .atPriority(1)
                        .willReturn(
                                okJson(
                                        "{\"smssp_response\":\"{\\\"CountryOfResidence\\\":[\\\"BE\\\"],\\\"LegalName\\\":{\\\"value\\\":\\\"ACME\\\"}}\"}")));
        callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes",
                eid,
                null,
                204);
        JsonNode attrs2 =
                get("/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes", Tokens.notary());
        assertThat(attrs2).hasSize(2);
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", eid, null, 200);
        callJson(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes",
                eid,
                null,
                409);
        callJson(
                HttpMethod.PUT,
                "/v1/onboardingProcedureTemplates/" + t.get("id").asString() + "/validationRules",
                Tokens.manager(),
                Map.of("content", List.of()),
                200);
    }
}
