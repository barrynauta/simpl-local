package eu.europa.ec.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Value;
import tools.jackson.databind.JsonNode;

/** End-to-end behaviour of the API against a real PostgreSQL and stubbed dependencies. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@org.junit.jupiter.api.extension.ExtendWith(org.springframework.boot.test.system.OutputCaptureExtension.class)
class ApiIntegrationTest extends IntegrationTestBase {

    static final byte[] PDF = "%PDF-1.4\n%test\n%%EOF\n".getBytes();

    @Value("${local.server.port}")
    int port;

    Http http;
    String pdfMime;
    String textMime;
    JsonNode consumer; // presence (required) + content check (not required)
    JsonNode dataProvider; // presence (required, forApproval): automatic approval
    JsonNode infra; // content check required: temporarily rejected on a 'reject' document

    @BeforeAll
    void setUp() {
        http = new Http(port);
        JsonNode mimes =
                http.call("GET", "/v1/mimeTypes?size=100", Http.manager(), null).json();
        for (JsonNode m : mimes.get("content")) {
            if (m.get("value").asString().equals("application/pdf")) {
                pdfMime = m.get("id").asString();
            }
            if (m.get("value").asString().equals("text/plain")) {
                textMime = m.get("id").asString();
            }
        }
        consumer = template("CONSUMER", pdfMime, "DOCUMENT_CONTENT_CHECK", false, false);
        dataProvider = template("DATA_PROVIDER", textMime, null, true, true);
        infra = template("INFRASTRUCTURE_PROVIDER", textMime, "DOCUMENT_CONTENT_CHECK", true, false);
    }

    JsonNode template(String type, String mime, String extraRule, boolean extraRequired, boolean forApproval) {
        Http.Resp r = http.call(
                "POST",
                "/v1/onboardingProcedureTemplates",
                Http.manager(),
                Map.of(
                        "participantType",
                        Map.of("value", type),
                        "description",
                        type + " template",
                        "documentTemplates",
                        List.of(
                                Map.of(
                                        "name",
                                        "Registration",
                                        "description",
                                        "Registration extract",
                                        "mandatory",
                                        true,
                                        "mimeType",
                                        Map.of("id", mime)),
                                Map.of(
                                        "name",
                                        "eID",
                                        "description",
                                        "eIDAS document",
                                        "mandatory",
                                        false,
                                        "mimeType",
                                        Map.of("id", textMime),
                                        "type",
                                        "EIDAS")),
                        "identityAttributes",
                        List.of(Map.of("code", "CONSUMER")),
                        "expirationTimeframe",
                        30,
                        "expirationTimeframeTimeUnit",
                        "DAY",
                        "applicationInstructions",
                        "Please upload the documents."));
        assertThat(r.status()).as(r.raw().body()).isEqualTo(201);
        JsonNode t = r.json();
        String id = t.get("id").asString();
        String docId = t.get("documentTemplates").get(0).get("id").asString();
        Http.Resp rule = http.call(
                "POST",
                "/v1/onboardingProcedureTemplates/" + id + "/validationRules",
                Http.manager(),
                Map.of(
                        "ruleType",
                        "DOCUMENT_PRESENCE_CHECK",
                        "name",
                        "Registration present",
                        "description",
                        "presence",
                        "validSince",
                        "2020-01-01T00:00:00Z",
                        "active",
                        true,
                        "forApproval",
                        forApproval,
                        "required",
                        true,
                        "documentTemplate",
                        Map.of("id", docId)));
        assertThat(rule.status()).as(rule.raw().body()).isEqualTo(201);
        if (extraRule != null) {
            Http.Resp content = http.call(
                    "POST",
                    "/v1/onboardingProcedureTemplates/" + id + "/validationRules",
                    Http.manager(),
                    Map.of(
                            "ruleType",
                            extraRule,
                            "name",
                            "Registration valid",
                            "description",
                            "content",
                            "validSince",
                            "2020-01-01T00:00:00Z",
                            "active",
                            true,
                            "forApproval",
                            false,
                            "required",
                            extraRequired,
                            "documentTemplate",
                            Map.of("id", docId),
                            "validationUri",
                            stubsUrl() + "/validator"));
            assertThat(content.status()).as(content.raw().body()).isEqualTo(201);
        }
        return t;
    }

    JsonNode create(String applicantToken, JsonNode template, String org) {
        Http.Resp r = http.call(
                "POST",
                "/tier1/v2/onboardingRequests",
                applicantToken,
                Map.of(
                        "organization",
                        org,
                        "contactEmail",
                        "contact@example.org",
                        "onboardingProcedureTemplate",
                        Map.of("id", template.get("id").asString())));
        assertThat(r.status()).as(r.raw().body()).isEqualTo(201);
        return r.json();
    }

    Http.Resp upload(String token, JsonNode request, String filename, byte[] content) {
        String docId = request.get("documents").get(0).get("id").asString();
        return http.call(
                "PATCH",
                "/v1/onboardingRequests/" + request.get("id").asString() + "/documents",
                token,
                Map.of(
                        "id",
                        docId,
                        "filename",
                        filename,
                        "content",
                        Base64.getEncoder().encodeToString(content)));
    }

    String waitWhileEvaluating(String token, String id) {
        Instant end = Instant.now().plus(Duration.ofSeconds(20));
        String status;
        do {
            status = http.call("GET", "/v1/onboardingRequests/" + id, token, null)
                    .json()
                    .get("status")
                    .get("value")
                    .asString();
            if (!status.equals("EVALUATING")) {
                return status;
            }
            sleep(200);
        } while (Instant.now().isBefore(end));
        return status;
    }

    static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static String org() {
        return "Org " + UUID.randomUUID();
    }

    // ----- creation -----

    @Test
    void createCopiesTemplateAndRefusesDuplicateOrganisation() {
        String a = Http.applicant("dup-" + UUID.randomUUID());
        String org = org();
        JsonNode r = create(a, consumer, org);
        assertThat(r.get("status").get("value").asString()).isEqualTo("IN_PROGRESS");
        assertThat(r.get("status").get("label").asString()).isEqualTo("IN PROGRESS");
        assertThat(r.get("documents")).hasSize(2);
        assertThat(r.get("expirationTimeframe").asLong()).isEqualTo(30);
        assertThat(r.get("applicant").get("username").asString()).startsWith("dup-");
        assertThat(r.get("onboardingTemplate").get("applicationInstructions").asString())
                .isEqualTo("Please upload the documents.");
        Http.Resp dup = http.call(
                "POST",
                "/tier1/v2/onboardingRequests",
                a,
                Map.of(
                        "organization",
                        "  " + org.toUpperCase() + " ",
                        "contactEmail",
                        "c@example.org",
                        "participantType",
                        Map.of("value", "CONSUMER")));
        assertThat(dup.status()).isEqualTo(409);
        assertThat(dup.json().get("detail").asString())
                .isEqualTo("It is not possible to create multiple onboarding requests with the same organisation name");
        assertThat(dup.header("Content-Type")).startsWith("application/problem+json");
        assertThat(dup.json().get("type").asString()).isEqualTo("urn:problem-type:simpl:conflict");
    }

    @Test
    void createValidatesBody() {
        String a = Http.applicant("val-" + UUID.randomUUID());
        assertThat(http.call("POST", "/tier1/v2/onboardingRequests", a, Map.of("organization", "x"))
                        .status())
                .isEqualTo(400);
        assertThat(http.call(
                                "POST",
                                "/tier1/v2/onboardingRequests",
                                a,
                                Map.of(
                                        "organization",
                                        "x",
                                        "contactEmail",
                                        "c@example.org",
                                        "participantType",
                                        Map.of("value", "NOPE")))
                        .status())
                .isEqualTo(400);
        assertThat(http.call("POST", "/tier1/v2/onboardingRequests", a, "{not json")
                        .status())
                .isEqualTo(400);
    }

    // ----- applicant isolation -----

    @Test
    void applicantSeesOnlyOwnRequests() {
        String a = Http.applicant("own-" + UUID.randomUUID());
        String b = Http.applicant("other-" + UUID.randomUUID());
        JsonNode r = create(a, consumer, org());
        String id = r.get("id").asString();
        assertThat(http.call("GET", "/v1/onboardingRequests/" + id, b, null).status())
                .isEqualTo(404);
        JsonNode page =
                http.call("GET", "/v1/onboardingRequests?size=100", b, null).json();
        assertThat(page.get("content").findValuesAsString("id")).doesNotContain(id);
        JsonNode mine =
                http.call("GET", "/v1/onboardingRequests?size=100", a, null).json();
        assertThat(mine.get("content").findValuesAsString("id")).contains(id);
        assertThat(http.call("GET", "/v1/onboardingRequests/" + id, Http.notary(), null)
                        .status())
                .isEqualTo(200);
    }

    @Test
    void searchFiltersAndPaging() {
        String a = Http.applicant("search-" + UUID.randomUUID());
        String org = org();
        create(a, consumer, org);
        JsonNode byOrg = http.call(
                        "GET",
                        "/v1/onboardingRequests?organization="
                                + org.substring(4, 20).toUpperCase() + "&size=5&sort=organization,desc",
                        Http.notary(),
                        null)
                .json();
        assertThat(byOrg.get("content")).hasSize(1);
        assertThat(byOrg.get("page").get("size").asInt()).isEqualTo(5);
        JsonNode past = http.call("GET", "/v1/onboardingRequests?page=999&size=abc", Http.notary(), null)
                .json();
        assertThat(past.get("content")).isEmpty();
        assertThat(past.get("empty").asBoolean()).isTrue();
        // fuzz findings: an offset beyond the store's int range and a multipart type without a boundary
        assertThat(http.call("GET", "/v1/onboardingRequests?page=162700685", Http.notary(), null)
                        .json()
                        .get("content"))
                .isEmpty();
        assertThat(http.call(
                                "GET",
                                "/v1/mimeTypes",
                                Http.manager(),
                                null,
                                Map.of("Content-Type", "multipart/form-data"))
                        .status())
                .isEqualTo(200);
        assertThat(http.call(
                                "POST",
                                "/v1/mimeTypes",
                                Http.manager(),
                                "x",
                                Map.of("Content-Type", "multipart/form-data"))
                        .status())
                .isEqualTo(415);
        assertThat(http.call("GET", "/v1/onboardingRequests?status=NOPE", Http.notary(), null)
                        .status())
                .isEqualTo(400);
        assertThat(http.call(
                                "GET",
                                "/v1/onboardingRequests?status=IN_PROGRESS&creationTimestampFrom=2020-01-01T00:00:00Z",
                                Http.notary(),
                                null)
                        .status())
                .isEqualTo(200);
    }

    // ----- documents, comments, submit -----

    @Test
    void uploadChecksSignatureSizeAndStatus() {
        String a = Http.applicant("upl-" + UUID.randomUUID());
        JsonNode r = create(a, consumer, org());
        assertThat(upload(a, r, "x.pdf", "not a pdf".getBytes()).status()).isEqualTo(400);
        assertThat(upload(a, r, "x.pdf", new byte[5000]).status()).isEqualTo(413);
        Http.Resp ok = upload(a, r, "x.pdf", PDF);
        assertThat(ok.status()).isEqualTo(200);
        assertThat(ok.json().get("documents").get(0).get("hasContent").asBoolean())
                .isTrue();
        String id = r.get("id").asString();
        String docId = r.get("documents").get(0).get("id").asString();
        Http.Resp doc = http.call("GET", "/v1/onboardingRequests/" + id + "/documents/" + docId, a, null);
        assertThat(Base64.getDecoder().decode(doc.json().get("content").asString()))
                .isEqualTo(PDF);
        Http.Resp unknownSlot = http.call(
                "PATCH",
                "/v1/onboardingRequests/" + id + "/documents",
                a,
                Map.of(
                        "id",
                        UUID.randomUUID().toString(),
                        "filename",
                        "a.pdf",
                        "content",
                        Base64.getEncoder().encodeToString(PDF)));
        assertThat(unknownSlot.status()).isEqualTo(400);
        assertThat(http.call("DELETE", "/v1/onboardingRequests/" + id + "/documents/" + docId, a, null)
                        .status())
                .isEqualTo(204);
        Http.Resp submit = http.call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null);
        assertThat(submit.status()).isEqualTo(400);
        assertThat(submit.json().get("detail").asString()).isEqualTo("Missing mandatory documents");
    }

    @Test
    void commentsFollowStatusRules() {
        String a = Http.applicant("cmt-" + UUID.randomUUID());
        JsonNode r = create(a, consumer, org());
        String id = r.get("id").asString();
        Http.Resp c = http.call("POST", "/v1/onboardingRequests/" + id + "/comments", a, Map.of("content", "Hello"));
        assertThat(c.status()).isEqualTo(200);
        assertThat(c.json().get("comments").get(0).get("author").asString()).startsWith("cmt-");
        Http.Resp notary = http.call(
                "POST", "/v1/onboardingRequests/" + id + "/comments", Http.notary(), Map.of("content", "Too early"));
        assertThat(notary.status()).isEqualTo(409);
        assertThat(notary.json().get("detail").asString()).isEqualTo("Operation not permitted");
        assertThat(http.call("POST", "/v1/onboardingRequests/" + id + "/comments", a, Map.of("content", " "))
                        .status())
                .isEqualTo(400);
    }

    @Test
    void submitEvaluatesReviewRevisionAndReject() {
        String a = Http.applicant("flow-" + UUID.randomUUID());
        JsonNode r = create(a, consumer, org());
        String id = r.get("id").asString();
        upload(a, r, "good.pdf", PDF);
        Http.Resp submit = http.call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null);
        assertThat(submit.status()).isEqualTo(200);
        assertThat(waitWhileEvaluating(a, id)).isEqualTo("IN_REVIEW");
        JsonNode executions = http.call("GET", "/v1/onboardingRequests/" + id, a, null)
                .json()
                .get("documents")
                .get(0)
                .get("ruleExecutions");
        assertThat(executions.findValuesAsString("status")).containsOnly("SUCCESS");
        assertThat(http.call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null)
                        .status())
                .isEqualTo(400);
        Http.Resp extra = http.call(
                "POST",
                "/v1/onboardingRequests/" + id + "/documents",
                Http.notary(),
                Map.of("description", "Bank statement", "mimeType", Map.of("id", pdfMime)));
        assertThat(extra.status()).isEqualTo(200);
        assertThat(extra.json().get("documents")).hasSize(3);
        Http.Resp revision =
                http.call("POST", "/v1/onboardingRequests/" + id + "/requestRevision", Http.notary(), null);
        assertThat(revision.json().get("status").get("value").asString()).isEqualTo("IN_PROGRESS");
        Http.Resp missing = http.call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null);
        assertThat(missing.json().get("detail").asString()).isEqualTo("Missing mandatory documents");
        String extraId = extra.json().get("documents").get(2).get("id").asString();
        http.call(
                "PATCH",
                "/v1/onboardingRequests/" + id + "/documents",
                a,
                Map.of(
                        "id",
                        extraId,
                        "filename",
                        "bank.pdf",
                        "content",
                        Base64.getEncoder().encodeToString(PDF)));
        assertThat(http.call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null)
                        .status())
                .isEqualTo(200);
        assertThat(waitWhileEvaluating(a, id)).isEqualTo("IN_REVIEW");
        assertThat(http.call("POST", "/v1/onboardingRequests/" + id + "/reject", Http.notary(), Map.of())
                        .status())
                .isEqualTo(400);
        Http.Resp rejected = http.call(
                "POST",
                "/v1/onboardingRequests/" + id + "/reject",
                Http.notary(),
                Map.of("rejectionCause", "Incomplete"));
        assertThat(rejected.json().get("rejectionCause").asString()).isEqualTo("Incomplete");
        Http.Resp again = http.call("POST", "/v1/onboardingRequests/" + id + "/approve", Http.notary(), null);
        assertThat(again.status()).isEqualTo(400);
        assertThat(again.json().get("detail").asString()).isEqualTo("Operation not permitted");
        assertThat(http.call("DELETE", "/v1/onboardingRequests/" + id, a, null).status())
                .isEqualTo(409);
        assertThat(http.call("DELETE", "/v1/onboardingRequests/" + id, Http.other(), null)
                        .status())
                .isEqualTo(403);
        assertThat(http.call("DELETE", "/v1/onboardingRequests/" + id, Http.notary(), null)
                        .status())
                .isEqualTo(204);
        assertThat(http.call("GET", "/v1/onboardingRequests/" + id, Http.notary(), null)
                        .status())
                .isEqualTo(404);
    }

    @Test
    void faultRulesCanBeReEvaluated() {
        String a = Http.applicant("fault-" + UUID.randomUUID());
        JsonNode r = create(a, consumer, org());
        String id = r.get("id").asString();
        assertThat(http.call("POST", "/v1/onboardingRequests/" + id + "/evaluateFaultRules", Http.notary(), null)
                        .status())
                .isEqualTo(400);
        upload(a, r, "fault.pdf", PDF);
        http.call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null);
        assertThat(waitWhileEvaluating(a, id)).isEqualTo("IN_REVIEW");
        JsonNode docs =
                http.call("GET", "/v1/onboardingRequests/" + id, a, null).json().get("documents");
        assertThat(docs.get(0).get("ruleExecutions").findValuesAsString("status"))
                .contains("FAULT");
        assertThat(http.call("POST", "/v1/onboardingRequests/" + id + "/evaluateFaultRules", Http.notary(), null)
                        .status())
                .isEqualTo(204);
        assertThat(waitWhileEvaluating(a, id)).isEqualTo("IN_REVIEW");
        Http.Resp none = http.call("POST", "/v1/onboardingRequests/" + id + "/requestRevision", Http.notary(), null);
        assertThat(none.status()).isEqualTo(200);
    }

    @Test
    void requiredRejectedRuleReturnsForCorrection() {
        String a = Http.applicant("rej-" + UUID.randomUUID());
        JsonNode r = create(a, infra, org());
        String id = r.get("id").asString();
        upload(a, r, "reject.txt", "content".getBytes());
        http.call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null);
        assertThat(waitWhileEvaluating(a, id)).isEqualTo("IN_PROGRESS");
        JsonNode exec = http.call("GET", "/v1/onboardingRequests/" + id, a, null)
                .json()
                .get("documents")
                .get(0)
                .get("ruleExecutions");
        assertThat(exec.findValuesAsString("status")).contains("REJECTED");
        assertThat(exec.findValues("remarks").toString()).contains("Not valid");
    }

    @Test
    void automaticApprovalCreatesParticipant() {
        String a = Http.applicant("auto-" + UUID.randomUUID());
        JsonNode r = create(a, dataProvider, org());
        String id = r.get("id").asString();
        upload(a, r, "doc.txt", "hello".getBytes());
        http.call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null);
        assertThat(waitWhileEvaluating(a, id)).isEqualTo("APPROVED");
        JsonNode approved =
                http.call("GET", "/v1/onboardingRequests/" + id, a, null).json();
        assertThat(approved.get("participantId").asString()).isEqualTo("6f1c1f9e-1111-4222-8333-944455556666");
    }

    @Test
    void manualApprovalAndCredentialId() {
        String a = Http.applicant("appr-" + UUID.randomUUID());
        JsonNode r = create(a, consumer, org());
        String id = r.get("id").asString();
        upload(a, r, "ok.pdf", PDF);
        http.call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null);
        waitWhileEvaluating(a, id);
        assertThat(http.call(
                                "PUT",
                                "/v1/onboardingRequests/" + id + "/identityAttributes",
                                Http.notary(),
                                List.of(Map.of("code", "UNKNOWN")))
                        .status())
                .isEqualTo(400);
        assertThat(http.call(
                                "PUT",
                                "/v1/onboardingRequests/" + id + "/identityAttributes",
                                Http.notary(),
                                List.of(Map.of("code", "RESEARCH")))
                        .status())
                .isEqualTo(204);
        assertThat(http.call("GET", "/v1/onboardingRequests/" + id + "/identityAttributes", a, null)
                        .json()
                        .findValuesAsString("code"))
                .containsExactly("RESEARCH");
        Http.Resp approved = http.call("POST", "/v1/onboardingRequests/" + id + "/approve", Http.notary(), null);
        assertThat(approved.status()).isEqualTo(200);
        assertThat(approved.json().get("status").get("value").asString()).isEqualTo("APPROVED");
        assertThat(http.call("PATCH", "/v1/onboardingRequests/" + id, a, Map.of("credentialId", "abc"))
                        .status())
                .isEqualTo(400);
        assertThat(http.call("PATCH", "/v1/onboardingRequests/" + id, a, Map.of())
                        .status())
                .isEqualTo(400);
        assertThat(http.call("PATCH", "/v1/onboardingRequests/" + id, a, Map.of("expirationTimeframe", 3))
                        .status())
                .isEqualTo(400);
        String cred = "8xtUs4eNBzu1eEkDdVLCYktyH5PS2YchwD5C8RYaYN8Q1wjjb5qGPszX1TJYxt9fa1";
        Http.Resp linked = http.call("PATCH", "/v1/onboardingRequests/" + id, a, Map.of("credentialId", cred));
        assertThat(linked.json().get("credentialId").asString()).isEqualTo(cred);
        Http.Resp timeframe = http.call(
                "PATCH",
                "/v1/onboardingRequests/" + id,
                Http.notary(),
                Map.of("expirationTimeframe", 5, "expirationTimeframeTimeUnit", "HOUR"));
        assertThat(timeframe.json().get("expirationTimeframeTimeUnit").asString())
                .isEqualTo("HOUR");
    }

    @Test
    void expiryRejectsWithCause() {
        String a = Http.applicant("exp-" + UUID.randomUUID());
        JsonNode r = create(a, consumer, org());
        String id = r.get("id").asString();
        http.call("PATCH", "/v1/onboardingRequests/" + id, Http.notary(), Map.of("expirationTimeframe", 0));
        Instant end = Instant.now().plusSeconds(15);
        JsonNode current;
        do {
            sleep(300);
            current = http.call("GET", "/v1/onboardingRequests/" + id, a, null).json();
        } while (!current.get("status").get("value").asString().equals("REJECTED")
                && Instant.now().isBefore(end));
        assertThat(current.get("status").get("value").asString()).isEqualTo("REJECTED");
        assertThat(current.get("rejectionCause").asString()).isEqualTo("Closed due to inactivity");
    }

    // ----- eIDAS -----

    @Test
    void eidasFetchAndRead() {
        String name = "eid-" + UUID.randomUUID();
        String plain = Http.applicant(name);
        String eid = Http.eidasApplicant(name);
        JsonNode r = create(plain, consumer, org());
        String id = r.get("id").asString();
        String uploadDoc = r.get("documents").get(0).get("id").asString();
        String eidasDoc = r.get("documents").get(1).get("id").asString();
        String path = "/v1/onboardingRequests/" + id + "/documents/";
        Http.Resp wrongType = http.call("POST", path + uploadDoc + "/eidasAttributes", eid, null);
        assertThat(wrongType.status()).isEqualTo(400);
        assertThat(wrongType.json().get("title").asString())
                .isEqualTo("This operation is allowed only on a document of type eIDAS");
        Http.Resp notEidas = http.call("POST", path + eidasDoc + "/eidasAttributes", plain, null);
        assertThat(notEidas.status()).isEqualTo(409);
        assertThat(notEidas.json().get("title").asString())
                .isEqualTo("Only users authenticated via eIDAS can upload this document");
        assertThat(http.call("GET", path + eidasDoc + "/eidasAttributes", plain, null)
                        .json())
                .isEmpty();
        assertThat(http.call("POST", path + eidasDoc + "/eidasAttributes", eid, null)
                        .status())
                .isEqualTo(204);
        JsonNode values = http.call("GET", path + eidasDoc + "/eidasAttributes", plain, null)
                .json();
        assertThat(values.findValuesAsString("value")).contains("Tester", "ACME Corp");
        assertThat(http.call("GET", "/v1/eidasAttributes", Http.manager(), null)
                        .json()
                        .size())
                .isGreaterThan(10);
    }

    // ----- templates, rules, MIME types -----

    @Test
    void templateCrud() {
        Http.Resp unknown =
                http.call("GET", "/v1/onboardingProcedureTemplates/" + UUID.randomUUID(), Http.manager(), null);
        assertThat(unknown.status()).isEqualTo(204);
        String id = consumer.get("id").asString();
        Http.Resp dup = http.call(
                "POST",
                "/v1/onboardingProcedureTemplates",
                Http.manager(),
                Map.of(
                        "participantType",
                        Map.of("value", "CONSUMER"),
                        "documentTemplates",
                        List.of(),
                        "identityAttributes",
                        List.of(),
                        "expirationTimeframe",
                        1,
                        "expirationTimeframeTimeUnit",
                        "DAY"));
        assertThat(dup.status()).isEqualTo(409);
        JsonNode t = http.call("GET", "/v1/onboardingProcedureTemplates/" + id, Http.manager(), null)
                .json();
        // a document template used by a rule cannot be removed (422); its type cannot change (400)
        Http.Resp remove = http.call(
                "PUT",
                "/v1/onboardingProcedureTemplates/" + id,
                Http.manager(),
                Map.of(
                        "documentTemplates",
                        List.of(),
                        "expirationTimeframe",
                        30,
                        "expirationTimeframeTimeUnit",
                        "DAY"));
        assertThat(remove.status()).isEqualTo(422);
        JsonNode doc0 = t.get("documentTemplates").get(0);
        Http.Resp typeChange = http.call(
                "PUT",
                "/v1/onboardingProcedureTemplates/" + id,
                Http.manager(),
                Map.of(
                        "documentTemplates",
                        List.of(Map.of(
                                "id",
                                doc0.get("id").asString(),
                                "name",
                                "Registration",
                                "mandatory",
                                true,
                                "mimeType",
                                Map.of("id", pdfMime),
                                "type",
                                "EIDAS")),
                        "expirationTimeframe",
                        30,
                        "expirationTimeframeTimeUnit",
                        "DAY"));
        assertThat(typeChange.status()).isEqualTo(400);
        assertThat(http.call("DELETE", "/v1/onboardingProcedureTemplates/" + id, Http.manager(), null)
                        .status())
                .isEqualTo(409);
        assertThat(http.call(
                                "GET",
                                "/v1/onboardingProcedureTemplates/" + id + "/identityAttributes",
                                Http.manager(),
                                null)
                        .json()
                        .findValuesAsString("code"))
                .containsExactly("CONSUMER");
        Http.Resp app = http.call(
                "POST",
                "/v1/onboardingProcedureTemplates",
                Http.manager(),
                Map.of(
                        "participantType",
                        Map.of("value", "APPLICATION_PROVIDER"),
                        "documentTemplates",
                        List.of(
                                Map.of(
                                        "name",
                                        "A",
                                        "mandatory",
                                        true,
                                        "mimeType",
                                        Map.of("id", pdfMime),
                                        "type",
                                        "EIDAS"),
                                Map.of(
                                        "name",
                                        "B",
                                        "mandatory",
                                        true,
                                        "mimeType",
                                        Map.of("id", pdfMime),
                                        "type",
                                        "EIDAS")),
                        "identityAttributes",
                        List.of(),
                        "expirationTimeframe",
                        1,
                        "expirationTimeframeTimeUnit",
                        "DAY"));
        assertThat(app.status()).isEqualTo(409);
        assertThat(app.json().get("detail").asString())
                .isEqualTo("There can be only one document template of type eIDAS for each onboarding template");
        Http.Resp ok = http.call(
                "POST",
                "/v1/onboardingProcedureTemplates",
                Http.manager(),
                Map.of(
                        "participantType",
                        Map.of("value", "APPLICATION_PROVIDER"),
                        "documentTemplates",
                        List.of(),
                        "identityAttributes",
                        List.of(),
                        "expirationTimeframe",
                        0,
                        "expirationTimeframeTimeUnit",
                        "HOUR"));
        assertThat(ok.status()).isEqualTo(201);
        String appId = ok.json().get("id").asString();
        assertThat(http.call(
                                "PUT",
                                "/v1/onboardingProcedureTemplates/" + appId + "/identityAttributes",
                                Http.manager(),
                                List.of(Map.of("code", "X")))
                        .status())
                .isEqualTo(204);
        assertThat(http.call("DELETE", "/v1/onboardingProcedureTemplates/" + appId, Http.manager(), null)
                        .status())
                .isEqualTo(204);
        assertThat(http.call("PUT", "/v1/onboardingProcedureTemplates/" + appId, Http.manager(), Map.of())
                        .status())
                .isEqualTo(404);
    }

    @Test
    void rulesCrudAndBulkReplace() {
        String id = dataProvider.get("id").asString();
        String base = "/v1/onboardingProcedureTemplates/" + id + "/validationRules";
        JsonNode list = http.call("GET", base, Http.manager(), null).json().get("content");
        assertThat(list).isNotEmpty();
        String docId = dataProvider.get("documentTemplates").get(0).get("id").asString();
        String eidasDoc = dataProvider.get("documentTemplates").get(1).get("id").asString();
        String eidasAttr = http.call("GET", "/v1/eidasAttributes", Http.manager(), null)
                .json()
                .get(0)
                .get("id")
                .asString();
        Map<String, Object> composite = Map.of(
                "ruleType",
                "COMPOSITE",
                "name",
                "Either",
                "description",
                "c",
                "validSince",
                "2020-01-01T00:00:00Z",
                "active",
                false,
                "forApproval",
                false,
                "required",
                false,
                "strategy",
                "AT_LEAST_ONE",
                "rules",
                List.of(
                        Map.of(
                                "ruleType",
                                "DOCUMENT_PRESENCE_CHECK",
                                "name",
                                "p",
                                "validSince",
                                "2020-01-01T00:00:00Z",
                                "documentTemplate",
                                Map.of("id", docId)),
                        Map.of(
                                "ruleType",
                                "EIDAS",
                                "name",
                                "e",
                                "validSince",
                                "2020-01-01T00:00:00Z",
                                "documentTemplate",
                                Map.of("id", eidasDoc),
                                "eidasPersonType",
                                "NATURAL_PERSON",
                                "eidasAttribute",
                                Map.of("id", eidasAttr),
                                "eidasAttributeCondition",
                                "CONTAINS",
                                "eidasAttributeValue",
                                "x")));
        Http.Resp created = http.call("POST", base, Http.manager(), composite);
        assertThat(created.status()).as(created.raw().body()).isEqualTo(201);
        assertThat(created.json().get("rules")).hasSize(2);
        String ruleId = created.json().get("id").asString();
        assertThat(http.call("GET", base + "/" + ruleId, Http.manager(), null)
                        .json()
                        .get("used")
                        .asBoolean())
                .isFalse();
        Http.Resp oneChild = http.call(
                "POST",
                base,
                Http.manager(),
                Map.of(
                        "ruleType",
                        "COMPOSITE",
                        "name",
                        "x",
                        "validSince",
                        "2020-01-01T00:00:00Z",
                        "active",
                        true,
                        "forApproval",
                        false,
                        "required",
                        false,
                        "strategy",
                        "ALL",
                        "rules",
                        List.of(Map.of(
                                "ruleType",
                                "DOCUMENT_PRESENCE_CHECK",
                                "name",
                                "p",
                                "validSince",
                                "2020-01-01T00:00:00Z",
                                "documentTemplate",
                                Map.of("id", docId)))));
        assertThat(oneChild.status()).isEqualTo(400);
        Http.Resp throwaway = http.call(
                "POST",
                base,
                Http.manager(),
                Map.of(
                        "ruleType",
                        "DOCUMENT_PRESENCE_CHECK",
                        "name",
                        "Throwaway",
                        "validSince",
                        "2020-01-01T00:00:00Z",
                        "active",
                        true,
                        "forApproval",
                        false,
                        "required",
                        false,
                        "documentTemplate",
                        Map.of("id", docId)));
        assertThat(throwaway.status()).isEqualTo(201);
        // bulk PUT replaces the list: everything except the throwaway rule is kept, the composite is renamed
        List<Object> keep = new java.util.ArrayList<>();
        for (JsonNode rule : http.call("GET", base + "?size=100", Http.manager(), null)
                .json()
                .get("content")) {
            String rid = rule.get("id").asString();
            if (rid.equals(ruleId)) {
                Map<String, Object> renamed = new java.util.HashMap<>(composite);
                renamed.put("id", ruleId);
                renamed.put("name", "Renamed");
                keep.add(renamed);
            } else if (!rid.equals(throwaway.json().get("id").asString())) {
                keep.add(rule);
            }
        }
        Http.Resp bulk = http.call("PUT", base, Http.manager(), Map.of("content", keep));
        assertThat(bulk.status()).as(bulk.raw().body()).isEqualTo(200);
        assertThat(bulk.json().get("content")).hasSize(keep.size());
        assertThat(bulk.json().get("content").findValuesAsString("name"))
                .contains("Renamed")
                .doesNotContain("Throwaway");
        assertThat(http.call("DELETE", base + "/" + ruleId, Http.manager(), null)
                        .status())
                .isEqualTo(204);
        assertThat(http.call("GET", base + "/" + ruleId, Http.manager(), null).status())
                .isEqualTo(404);
    }

    @Test
    void adminChangesAreAudited(org.springframework.boot.test.system.CapturedOutput output) {
        http.call("POST", "/v1/mimeTypes", Http.manager(), Map.of("value", "image/tiff", "description", "TIFF"));
        assertThat(output.getOut())
                .contains("\"logger\":\"audit\"")
                .contains("Administration change POST /v1/mimeTypes")
                .contains("\"actor\":\"manager1");
    }

    @Test
    void mimeTypes() {
        String value = "application/vnd.ms-excel";
        Http.Resp created =
                http.call("POST", "/v1/mimeTypes", Http.manager(), Map.of("value", value, "description", "XLS"));
        assertThat(created.status()).isIn(201, 409);
        assertThat(http.call("POST", "/v1/mimeTypes", Http.manager(), Map.of("value", value, "description", "dup"))
                        .status())
                .isEqualTo(409);
        assertThat(http.call(
                                "POST",
                                "/v1/mimeTypes",
                                Http.manager(),
                                Map.of("value", "foo/bar-none", "description", "x"))
                        .status())
                .isEqualTo(422);
        assertThat(http.call("GET", "/v1/mimeTypes/supported?search=pdf", Http.manager(), null)
                        .json()
                        .toString())
                .contains("application/pdf");
        assertThat(http.call("PUT", "/v1/mimeTypes/supported", Http.manager(), Map.of())
                        .status())
                .isEqualTo(405);
        assertThat(http.call("DELETE", "/v1/mimeTypes/" + pdfMime, Http.manager(), null)
                        .status())
                .isEqualTo(409);
        Http.Resp extra =
                http.call("POST", "/v1/mimeTypes", Http.manager(), Map.of("value", "image/gif", "description", "GIF"));
        String gif = extra.status() == 201 ? extra.json().get("id").asString() : null;
        if (gif != null) {
            assertThat(http.call("PUT", "/v1/mimeTypes/" + gif, Http.manager(), Map.of("description", "x"))
                            .status())
                    .isEqualTo(400);
            assertThat(http.call("PUT", "/v1/mimeTypes/" + gif, Http.manager(), Map.of("value", "image/gif"))
                            .json()
                            .has("description"))
                    .isFalse();
            assertThat(http.call("DELETE", "/v1/mimeTypes/" + gif, Http.manager(), null)
                            .status())
                    .isEqualTo(204);
        }
        assertThat(http.call("GET", "/v1/mimeTypes/" + UUID.randomUUID(), Http.manager(), null)
                        .status())
                .isEqualTo(404);
    }

    @Test
    void referenceDataAndUser() {
        assertThat(http.call("GET", "/v1/participantTypes", null, null).json()).hasSize(4);
        JsonNode statuses =
                http.call("GET", "/v1/onboardingStatus", Http.notary(), null).json();
        assertThat(statuses.findValuesAsString("label")).contains("IN REVIEW");
        String inReview = statuses.get(2).get("id").asString();
        assertThat(http.call("PATCH", "/v1/onboardingStatus/" + inReview + "?label=IN%20REVIEW", Http.manager(), null)
                        .status())
                .isEqualTo(204);
        assertThat(http.call("PATCH", "/v1/onboardingStatus/" + UUID.randomUUID() + "?label=x", Http.manager(), null)
                        .status())
                .isEqualTo(404);
        JsonNode user = http.call("GET", "/tier1/v2/user", Http.eidasApplicant("sess1"), null)
                .json();
        assertThat(user.get("authProvider").asString()).isEqualTo("EIDAS");
        assertThat(http.call("GET", "/v1/user/onboardingData", Http.applicant("nodata"), null)
                        .json()
                        .get("username")
                        .asString())
                .isEqualTo("nodata");
        assertThat(http.call("GET", "/v1/info/version", null, null)
                        .json()
                        .get("build")
                        .get("version")
                        .asString())
                .isNotBlank();
        assertThat(http.call("GET", "/openapi/onboarding-v1.yaml", null, null).status())
                .isEqualTo(200);
    }

    @Test
    void accountDeletionRemovesOpenRequests() {
        String name = "gone-" + UUID.randomUUID();
        String a = Http.applicant(name);
        String id = create(a, consumer, org()).get("id").asString();
        assertThat(http.call("DELETE", "/tier1/v2/user", a, null).status()).isEqualTo(204);
        Instant end = Instant.now().plusSeconds(15);
        int status;
        do {
            sleep(300);
            status = http.call("GET", "/v1/onboardingRequests/" + id, Http.notary(), null)
                    .status();
        } while (status != 404 && Instant.now().isBefore(end));
        assertThat(status).isEqualTo(404);
    }

    // ----- one test per problem type -----

    @Test
    void problemTypes() {
        String a = Http.applicant("pt-" + UUID.randomUUID());
        assertProblem(http.call("POST", "/tier1/v2/onboardingRequests", a, Map.of()), 400, "badRequest");
        assertProblem(http.call("GET", "/v1/onboardingRequests", null, null), 401, "unauthorized");
        assertProblem(
                http.call("DELETE", "/v1/onboardingRequests/" + UUID.randomUUID(), Http.other(), null),
                403,
                "forbidden");
        assertProblem(http.call("GET", "/v1/onboardingRequests/" + UUID.randomUUID(), a, null), 404, "notFound");
        assertProblem(http.call("GET", "/v1/onboardingRequests/not-a-uuid", a, null), 400, "badRequest");
        String org = org();
        create(a, consumer, org);
        assertProblem(
                http.call(
                        "POST",
                        "/tier1/v2/onboardingRequests",
                        a,
                        Map.of(
                                "organization",
                                org,
                                "contactEmail",
                                "c@example.org",
                                "participantType",
                                Map.of("value", "CONSUMER"))),
                409,
                "conflict");
        assertProblem(
                http.call("POST", "/tier1/v2/onboardingRequests", a, "x".repeat(16 * 1024 * 1024)),
                413,
                "payloadTooLarge");
        assertProblem(
                http.call("POST", "/tier1/v2/onboardingRequests", a, "x", Map.of("Content-Type", "text/plain")),
                415,
                "unsupportedMediaType");
        assertProblem(
                http.call("POST", "/v1/mimeTypes", Http.manager(), Map.of("value", "x/unknown-zz")),
                422,
                "unprocessableEntity");
        Http.Resp methodNotAllowed = http.call("PUT", "/v1/participantTypes", null, Map.of());
        assertThat(methodNotAllowed.status()).isEqualTo(405);
        assertThat(methodNotAllowed.header("Content-Type")).startsWith("application/problem+json");
        Http.Resp notAcceptable =
                http.call("GET", "/v1/participantTypes", null, null, Map.of("Accept", "application/xml"));
        assertThat(notAcceptable.status()).isEqualTo(406);
    }

    @Test
    void dependencyFailureAnswers503() {
        String a = Http.applicant("dep-" + UUID.randomUUID());
        String id = create(a, consumer, org()).get("id").asString();
        STUBS.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(
                        com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo("/tier1/v2/identityAttributes"))
                .atPriority(1)
                .willReturn(com.github.tomakehurst.wiremock.client.WireMock.aResponse()
                        .withFault(com.github.tomakehurst.wiremock.http.Fault.CONNECTION_RESET_BY_PEER)));
        try {
            assertProblem(
                    http.call(
                            "PUT",
                            "/v1/onboardingRequests/" + id + "/identityAttributes",
                            Http.notary(),
                            List.of(Map.of("code", "RESEARCH"))),
                    503,
                    "serviceUnavailable");
        } finally {
            STUBS.resetAll();
            stubDefaults();
        }
    }

    void assertProblem(Http.Resp r, int status, String type) {
        assertThat(r.status()).as(r.raw().body()).isEqualTo(status);
        assertThat(r.header("Content-Type")).startsWith("application/problem+json");
        JsonNode p = r.json();
        assertThat(p.get("type").asString()).isEqualTo("urn:problem-type:simpl:" + type);
        assertThat(p.get("status").asInt()).isEqualTo(status);
        assertThat(p.get("title").asString()).isNotBlank();
        assertThat(p.get("detail").asString()).isNotBlank();
        assertThat(p.get("instance").asString()).startsWith("urn:uuid:");
        assertThat(r.raw().body()).doesNotContain("Exception").doesNotContain("at eu.europa");
    }
}
