package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;

/** End-to-end behaviour of onboarding v1 and tier1 v2 against PostgreSQL and the dependency stubs. */
class OnboardingFlowIntegrationTest extends IntegrationBase {

    /** Background jobs stay out of the way here; JobsIntegrationTest runs them fast. */
    @DynamicPropertySource
    static void slowJobs(DynamicPropertyRegistry r) {
        for (String job : List.of("mail", "expiry", "stuck", "retention", "account-deletion")) {
            r.add("onboarding." + job + "-job-interval", () -> "PT1H");
        }
    }

    static final String PDF_ID = "6f1c0a2e-0d5b-4c1e-9a51-000000000001";
    static final String PNG_ID = "6f1c0a2e-0d5b-4c1e-9a51-000000000002";
    static final Map<String, String> TYPE_IDS = Map.of(
            "CONSUMER", "8c6b2d1a-5f3e-4a77-8d2c-000000000001",
            "DATA_PROVIDER", "8c6b2d1a-5f3e-4a77-8d2c-000000000002",
            "INFRASTRUCTURE_PROVIDER", "8c6b2d1a-5f3e-4a77-8d2c-000000000003",
            "APPLICATION_PROVIDER", "8c6b2d1a-5f3e-4a77-8d2c-000000000004");
    static final String PDF = Base64.getEncoder().encodeToString("%PDF-1.4\n%%EOF\n".getBytes());

    // ---- helpers ----

    synchronized JsonNode template(String type, boolean eidasDoc) {
        for (JsonNode t : get("/v1/onboardingProcedureTemplates", MANAGER).body()) {
            if (type.equals(t.path("participantType").path("value").asString())) {
                return t;
            }
        }
        List<Object> docs = new java.util.ArrayList<>(List.of(Map.of("name", "Statutes", "description", "Company statutes",
                "mandatory", true, "mimeType", Map.of("id", PDF_ID), "type", "UPLOAD")));
        if (eidasDoc) {
            docs.add(Map.of("name", "eIDAS Document", "description", "eIDAS Document. Upload your eID identity",
                    "mandatory", false, "mimeType", Map.of("id", PDF_ID), "type", "EIDAS"));
        }
        Res r = call("POST", "/v1/onboardingProcedureTemplates", MANAGER, Map.of(
                "participantType", Map.of("id", TYPE_IDS.get(type)), "description", type,
                "documentTemplates", docs, "identityAttributes", List.of(Map.of("code", type)),
                "expirationTimeframe", 30, "expirationTimeframeTimeUnit", "DAY",
                "applicationInstructions", "Upload <b>signed</b> statutes"));
        assertThat(r.status()).as(r.raw()).isEqualTo(201);
        return r.body();
    }

    static String docTemplateId(JsonNode template, String name) {
        for (JsonNode d : template.path("documentTemplates")) {
            if (name.equals(d.path("name").asString())) {
                return d.path("id").asString();
            }
        }
        throw new AssertionError("no document template " + name);
    }

    Map<String, Object> contentRule(JsonNode template, String path, boolean forApproval) {
        return Map.of("ruleType", "DOCUMENT_CONTENT_CHECK", "name", "Content " + path, "description", "Validation",
                "validSince", "2020-01-01T00:00:00Z", "active", true, "forApproval", forApproval, "required", true,
                "documentTemplate", Map.of("id", docTemplateId(template, "Statutes")),
                "validationUri", validationUri(path));
    }

    JsonNode create(String token, String type, String organisation) {
        Res r = call("POST", "/tier1/v2/onboardingRequests", token, Map.of("organization", organisation,
                "contactEmail", "contact@example.org", "participantType", Map.of("value", type)));
        assertThat(r.status()).as(r.raw()).isEqualTo(201);
        return r.body();
    }

    JsonNode uploadAll(String token, JsonNode request) {
        JsonNode out = request;
        for (JsonNode d : request.path("documents")) {
            if ("EIDAS".equals(d.path("documentTemplate").path("type").asString())) {
                continue;
            }
            Res r = call("PATCH", "/v1/onboardingRequests/" + request.path("id").asString() + "/documents", token,
                    Map.of("id", d.path("id").asString(), "filename", "statutes.pdf", "content", PDF));
            assertThat(r.status()).as(r.raw()).isEqualTo(200);
            out = r.body();
        }
        return out;
    }

    static String status(JsonNode r) {
        return r.path("status").path("value").asString();
    }

    // ---- security and protocol (D4, D26) ----

    @Test
    void authenticationAndRoles() {
        Res none = get("/v1/onboardingRequests", null);
        assertThat(none.status()).isEqualTo(401);
        assertThat(none.type()).isEqualTo("urn:problem-type:simpl:onboarding:authenticationRequired");
        assertThat(none.response().headers().firstValue("Content-Type")).hasValueSatisfying(
                v -> assertThat(v).startsWith("application/problem+json"));

        assertThat(get("/v1/onboardingRequests", "not-a-jwt").status()).isEqualTo(401);
        assertThat(get("/v1/onboardingRequests", token("x", "SIMPL_AUTH", "SD_PUBLISHER")).status()).isEqualTo(403);
        assertThat(get("/v1/onboardingProcedureTemplates/" + UUID.randomUUID(), NOTARY).status()).isIn(403, 404);
        assertThat(call("POST", "/v1/mimeTypes", NOTARY, Map.of("value", "text/plain")).status()).isEqualTo(403);
    }

    @Test
    void undeclaredMethodAndUnknownPath() {
        Res r = call("PATCH", "/v1/participantTypes", MANAGER, "{}");
        assertThat(r.status()).isEqualTo(405);
        assertThat(r.type()).isEqualTo("urn:problem-type:simpl:onboarding:methodNotAllowed");
        assertThat(get("/v1/nothingHere", MANAGER).status()).isEqualTo(404);
        Res query = call("QUERY", "/v1/mimeTypes", MANAGER, null);
        assertThat(query.status()).isEqualTo(405);
        assertThat(query.response().headers().firstValue("Allow")).hasValueSatisfying(v -> assertThat(v).contains("GET"));
        assertThat(get("/v1/mimeTypes?page=0&=null", MANAGER).status()).isEqualTo(400);
        assertThat(get("/v1/mimeTypes?%1F=false", MANAGER).status()).isEqualTo(400);
        assertThat(call("PATCH", "/v1/onboardingStatus/" + UUID.randomUUID() + "?=null", MANAGER, null).status())
                .isEqualTo(404);
    }

    @Test
    void malformedBodiesAre400() {
        Res r = call("POST", "/tier1/v2/onboardingRequests", applicant("malformed-it"), "{not json");
        assertThat(r.status()).isEqualTo(400);
        r = call("POST", "/tier1/v2/onboardingRequests", applicant("malformed-it"),
                Map.of("organization", "X", "contactEmail", "bad", "participantType", Map.of("value", "CONSUMER")));
        assertThat(r.status()).isEqualTo(400);
        assertThat(get("/v1/onboardingRequests/not-a-uuid", NOTARY).status()).isEqualTo(400);
    }

    // ---- reference data ----

    @Test
    void referenceData() {
        assertThat(get("/v1/participantTypes", MANAGER).body()).hasSize(4);
        JsonNode statuses = get("/v1/onboardingStatus", NOTARY).body();
        assertThat(statuses).hasSize(5);
        assertThat(statuses.get(0).path("label").asString()).isEqualTo("In progress");
        assertThat(get("/v1/eidasAttributes", MANAGER).body().size()).isGreaterThan(5);
        assertThat(get("/v1/mimeTypes/supported?search=pdf", MANAGER).body().toString()).contains("application/pdf");
        assertThat(get("/v1/info/version", MANAGER).status()).isEqualTo(200);
        Res user = get("/tier1/v2/user", applicant("whoami-it"));
        assertThat(user.body().path("roles").toString()).contains("APPLICANT").doesNotContain("offline_access");
    }

    // ---- the main lifecycle (D7, D9, D10, D15, D17) ----

    @Test
    void consumerLifecycleWithRevisionAndApproval() {
        template("CONSUMER", false);
        String a = applicant("alice-it");
        JsonNode r = create(a, "CONSUMER", "Acme Lifecycle");
        String id = r.path("id").asString();
        assertThat(status(r)).isEqualTo("IN_PROGRESS");
        assertThat(r.path("applicant").path("email").asString()).isEqualTo("alice-it@onboarding.test");
        assertThat(r.path("onboardingTemplate").path("applicationInstructions").asString()).contains("<b>signed</b>");

        Res dup = call("POST", "/tier1/v2/onboardingRequests", a, Map.of("organization", "  acme LIFECYCLE ",
                "contactEmail", "c@example.org", "participantType", Map.of("value", "CONSUMER")));
        assertThat(dup.status()).isEqualTo(409);
        assertThat(dup.detail()).isEqualTo("It is not possible to create multiple onboarding requests with the same organisation name");

        assertThat(get("/v1/onboardingRequests/" + id, applicant("bob-it")).status()).isEqualTo(404);
        assertThat(call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null).detail())
                .isEqualTo("Missing mandatory documents");

        String docId = r.path("documents").get(0).path("id").asString();
        Res wrong = call("PATCH", "/v1/onboardingRequests/" + id + "/documents", a,
                Map.of("id", docId, "filename", "x.pdf", "content", Base64.getEncoder().encodeToString("hello".getBytes())));
        assertThat(wrong.status()).isEqualTo(400);
        uploadAll(a, r);
        Res doc = get("/v1/onboardingRequests/" + id + "/documents/" + docId, a);
        assertThat(doc.body().path("content").asString()).isEqualTo(PDF);
        assertThat(doc.body().path("filename").asString()).isEqualTo("statutes.pdf");

        assertThat(call("POST", "/v1/onboardingRequests/" + id + "/comments", a, Map.of("content", "Hello <script>")).status())
                .isEqualTo(200);
        Res submitted = call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null);
        assertThat(submitted.status()).as(submitted.raw()).isEqualTo(200);
        assertThat(status(submitted.body())).isEqualTo("IN_REVIEW");

        // D10: the applicant can no longer change the request; the notary can comment and ask for documents.
        assertThat(call("POST", "/v1/onboardingRequests/" + id + "/comments", a, Map.of("content", "x")).status()).isEqualTo(409);
        assertThat(call("POST", "/v1/onboardingRequests/" + id + "/comments", NOTARY, Map.of("content", "Please add a PNG")).status())
                .isEqualTo(200);
        Res more = call("POST", "/v1/onboardingRequests/" + id + "/documents", NOTARY,
                Map.of("description", "Logo", "mimeType", Map.of("id", PNG_ID)));
        assertThat(more.status()).as(more.raw()).isEqualTo(200);
        assertThat(status(more.body())).isEqualTo("IN_REVIEW");
        assertThat(more.body().path("documents")).hasSize(2);

        Res revision = call("POST", "/v1/onboardingRequests/" + id + "/requestRevision", NOTARY, null);
        assertThat(status(revision.body())).isEqualTo("IN_PROGRESS");
        assertThat(call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null).status()).isEqualTo(400);
        JsonNode extra = null;
        for (JsonNode d : revision.body().path("documents")) {
            if (d.path("documentTemplate").isMissingNode() || d.path("documentTemplate").isNull()) {
                extra = d;
            }
        }
        assertThat(extra).isNotNull();
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0};
        assertThat(call("PATCH", "/v1/onboardingRequests/" + id + "/documents", a, Map.of("id", extra.path("id").asString(),
                "filename", "logo.png", "content", Base64.getEncoder().encodeToString(png))).status()).isEqualTo(200);
        assertThat(status(call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null).body())).isEqualTo("IN_REVIEW");

        // D17 identity attributes and approval.
        assertThat(call("PUT", "/v1/onboardingRequests/" + id + "/identityAttributes", NOTARY,
                List.of(Map.of("code", "NO_SUCH_CODE"))).status()).isEqualTo(400);
        assertThat(call("PUT", "/v1/onboardingRequests/" + id + "/identityAttributes", NOTARY,
                List.of(Map.of("code", "CONSUMER"), Map.of("code", "DATA_SEARCHER"))).status()).isEqualTo(204);
        assertThat(get("/v1/onboardingRequests/" + id + "/identityAttributes", NOTARY).body()).hasSize(2);
        Res approved = call("POST", "/v1/onboardingRequests/" + id + "/approve", NOTARY, null);
        assertThat(approved.status()).as(approved.raw()).isEqualTo(200);
        assertThat(status(approved.body())).isEqualTo("APPROVED");
        assertThat(approved.body().path("participantId").asString()).isNotEmpty();
        assertThat(approved.body().path("comments")).hasSize(2);

        assertThat(call("DELETE", "/v1/onboardingRequests/" + id, a, null).status()).isEqualTo(409);
        assertThat(call("DELETE", "/v1/onboardingRequests/" + id, NOTARY, null).status()).isEqualTo(204);
        assertThat(get("/v1/onboardingRequests/" + id, NOTARY).status()).isEqualTo(404);
    }

    @Test
    void rejectNeedsACause() {
        template("CONSUMER", false);
        String a = applicant("carol-it");
        JsonNode r = uploadAll(a, create(a, "CONSUMER", "Reject Me"));
        String id = r.path("id").asString();
        assertThat(call("POST", "/v1/onboardingRequests/" + id + "/reject", NOTARY, Map.of("rejectionCause", "x")).status())
                .isEqualTo(409);
        call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null);
        assertThat(call("POST", "/v1/onboardingRequests/" + id + "/reject", NOTARY, Map.of("rejectionCause", "")).status())
                .isEqualTo(400);
        Res rej = call("POST", "/v1/onboardingRequests/" + id + "/reject", NOTARY, Map.of("rejectionCause", "Statutes unsigned"));
        assertThat(status(rej.body())).isEqualTo("REJECTED");
        assertThat(rej.body().path("rejectionCause").asString()).isEqualTo("Statutes unsigned");
        assertThat(call("DELETE", "/v1/onboardingRequests/" + id, a, null).status()).isEqualTo(409);
    }

    @Test
    void applicantDeletesOwnOpenRequestAndAccount() {
        template("CONSUMER", false);
        String a = applicant("dave-it");
        String id = create(a, "CONSUMER", "Delete Me").path("id").asString();
        assertThat(call("DELETE", "/v1/onboardingRequests/" + id, a, null).status()).isEqualTo(204);
        assertThat(get("/v1/onboardingRequests/" + id, a).status()).isEqualTo(404);
        assertThat(call("DELETE", "/tier1/v2/user", a, null).status()).isEqualTo(204);
    }

    // ---- evaluation (D8) ----

    @Test
    void successfulContentRuleApprovesAutomatically() throws Exception {
        JsonNode t = template("DATA_PROVIDER", true);
        String tid = t.path("id").asString();
        if (get("/v1/onboardingProcedureTemplates/" + tid + "/validationRules", MANAGER).body().path("content").isEmpty()) {
            Res rule = call("POST", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules", MANAGER,
                    contentRule(t, "", true));
            assertThat(rule.status()).as(rule.raw()).isEqualTo(201);
        }
        String a = applicant("erin-it");
        JsonNode r = uploadAll(a, create(a, "DATA_PROVIDER", "Auto Approve"));
        Res s = call("POST", "/v1/onboardingRequests/" + r.path("id").asString() + "/submit", a, null);
        assertThat(status(s.body())).isEqualTo("EVALUATING");
        JsonNode done = awaitEvaluation(r.path("id").asString(), a);
        assertThat(status(done)).isEqualTo("APPROVED");
        assertThat(done.toString()).contains("\"SUCCESS\"");
    }

    @Test
    void faultingRuleGoesToReviewAndCanBeRetried() throws Exception {
        JsonNode t = template("INFRASTRUCTURE_PROVIDER", false);
        String tid = t.path("id").asString();
        if (get("/v1/onboardingProcedureTemplates/" + tid + "/validationRules", MANAGER).body().path("content").isEmpty()) {
            assertThat(call("POST", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules", MANAGER,
                    contentRule(t, "/fault", false)).status()).isEqualTo(201);
        }
        String a = applicant("frank-it");
        JsonNode r = uploadAll(a, create(a, "INFRASTRUCTURE_PROVIDER", "Fault Path"));
        String id = r.path("id").asString();
        call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null);
        JsonNode done = awaitEvaluation(id, a);
        assertThat(status(done)).isEqualTo("IN_REVIEW");
        assertThat(done.toString()).contains("\"FAULT\"");
        assertThat(call("POST", "/v1/onboardingRequests/" + id + "/evaluateFaultRules", NOTARY, null).status()).isEqualTo(204);
        assertThat(status(awaitEvaluation(id, NOTARY))).isEqualTo("IN_REVIEW");
        // A rule that has run cannot be deleted (D52).
        String ruleId = get("/v1/onboardingProcedureTemplates/" + tid + "/validationRules", MANAGER).body()
                .path("content").get(0).path("id").asString();
        assertThat(call("DELETE", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules/" + ruleId, MANAGER, null)
                .status()).isEqualTo(409);
        assertThat(call("DELETE", "/v1/onboardingProcedureTemplates/" + tid, MANAGER, null).status()).isEqualTo(409);
    }

    // ---- eIDAS (D10, D53) ----

    @Test
    void eidasDocumentIsFetchedAndVerified() {
        JsonNode t = template("DATA_PROVIDER", true);
        String a = applicant("gina-it");
        JsonNode r = create(a, "DATA_PROVIDER", "Eidas Plain");
        String id = r.path("id").asString();
        String eidasDoc = null;
        for (JsonNode d : r.path("documents")) {
            if ("EIDAS".equals(d.path("documentTemplate").path("type").asString())) {
                eidasDoc = d.path("id").asString();
            }
        }
        assertThat(eidasDoc).as(t.toString()).isNotNull();
        Res denied = call("POST", "/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes", a, null);
        assertThat(denied.status()).isEqualTo(409);
        assertThat(denied.type()).endsWith("authenticationMethodNotAllowed");

        String e = token("hans-it", "EIDAS", "APPLICANT");
        r = create(e, "DATA_PROVIDER", "Eidas Org");
        id = r.path("id").asString();
        for (JsonNode d : r.path("documents")) {
            if ("EIDAS".equals(d.path("documentTemplate").path("type").asString())) {
                eidasDoc = d.path("id").asString();
            }
        }
        assertThat(get("/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes", e).status())
                .isIn(400, 404, 409);
        Res fetched = call("POST", "/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes", e, null);
        assertThat(fetched.status()).as(fetched.raw()).isEqualTo(204);
        Res attrs = get("/v1/onboardingRequests/" + id + "/documents/" + eidasDoc + "/eidasAttributes", e);
        assertThat(attrs.status()).isEqualTo(200);
        assertThat(attrs.raw()).contains("PersonIdentifier");
        JsonNode full = get("/v1/onboardingRequests/" + id, e).body();
        assertThat(full.toString()).contains("\"eidasSignatureVerified\":true");
        Res upload = call("PATCH", "/v1/onboardingRequests/" + id + "/documents", e,
                Map.of("id", eidasDoc, "filename", "x.pdf", "content", PDF));
        assertThat(upload.status()).isEqualTo(400);
    }

    // ---- search and paging (D16, D34) ----

    @Test
    void notarySearch() {
        template("CONSUMER", false);
        String a = applicant("ida-it");
        create(a, "CONSUMER", "Searchable Org One");
        create(a, "CONSUMER", "Searchable Org Two");
        JsonNode page = get("/v1/onboardingRequests?organization=searchable%20org&size=1&sort=organization,DESC", NOTARY).body();
        assertThat(page.path("page").path("totalElements").asInt()).isEqualTo(2);
        assertThat(page.path("content").get(0).path("organization").asString()).isEqualTo("Searchable Org Two");
        assertThat(get("/v1/onboardingRequests?email=IDA-IT@&status=IN_PROGRESS", NOTARY).body()
                .path("page").path("totalElements").asInt()).isEqualTo(2);
        assertThat(get("/v1/onboardingRequests?organization=searchable&page=5", NOTARY).body().path("content")).isEmpty();
        assertThat(get("/v1/onboardingRequests?size=101", NOTARY).status()).isEqualTo(400);
        JsonNode far = get("/v1/onboardingRequests?page=214748365&size=10", NOTARY).body();
        assertThat(far.path("content")).isEmpty();
        assertThat(far.path("page").path("totalElements").asInt()).isPositive();
        assertThat(get("/v1/onboardingRequests?sort=secret,ASC", NOTARY).status()).isEqualTo(400);
        assertThat(get("/v1/onboardingRequests?status=accepted", NOTARY).status()).isEqualTo(400);
        // An applicant sees only their own requests (D6).
        assertThat(get("/v1/onboardingRequests?organization=searchable", applicant("jack-it")).body()
                .path("page").path("totalElements").asInt()).isZero();
    }

    // ---- administration (D11, D21, D52, D63, D73) ----

    @Test
    void mimeTypeAdministration() {
        Res created = call("POST", "/v1/mimeTypes", MANAGER, Map.of("value", "text/csv", "description", "CSV"));
        assertThat(created.status()).as(created.raw()).isEqualTo(201);
        String id = created.body().path("id").asString();
        assertThat(call("POST", "/v1/mimeTypes", MANAGER, Map.of("value", "TEXT/CSV", "description", "dup")).status()).isEqualTo(409);
        assertThat(call("PUT", "/v1/mimeTypes/" + id, MANAGER, Map.of("id", id, "value", "text/csv", "description", "Comma separated"))
                .body().path("description").asString()).isEqualTo("Comma separated");
        assertThat(get("/v1/mimeTypes?size=100&sort=value,ASC", MANAGER).body().path("content").toString()).contains("text/csv");
        template("CONSUMER", false);
        assertThat(call("DELETE", "/v1/mimeTypes/" + PDF_ID, MANAGER, null).status()).isEqualTo(409);
        assertThat(call("DELETE", "/v1/mimeTypes/" + id, MANAGER, null).status()).isEqualTo(204);
        assertThat(get("/v1/mimeTypes/" + id, MANAGER).status()).isEqualTo(404);
    }

    @Test
    void templateAdministrationAndRules() throws Exception {
        String type = "APPLICATION_PROVIDER";
        Map<String, Object> body = Map.of("participantType", Map.of("id", TYPE_IDS.get(type)),
                "documentTemplates", List.of(Map.of("name", "Statutes", "description", "d", "mandatory", true,
                        "mimeType", Map.of("id", PDF_ID), "type", "UPLOAD")),
                "identityAttributes", List.of(Map.of("code", "UNKNOWN_CODE")),
                "expirationTimeframe", 2, "expirationTimeframeTimeUnit", "HOUR");
        assertThat(call("POST", "/v1/onboardingProcedureTemplates", MANAGER, body).status()).isEqualTo(400);
        JsonNode t = template(type, false);
        String tid = t.path("id").asString();
        assertThat(call("POST", "/v1/onboardingProcedureTemplates", MANAGER, Map.of(
                "participantType", Map.of("id", TYPE_IDS.get(type)), "documentTemplates", List.of(),
                "identityAttributes", List.of(), "expirationTimeframe", 2, "expirationTimeframeTimeUnit", "HOUR"))
                .status()).isEqualTo(409);
        assertThat(call("PUT", "/v1/onboardingProcedureTemplates/" + tid + "/identityAttributes", MANAGER,
                List.of(Map.of("code", type), Map.of("code", "SD_PUBLISHER"))).status()).isEqualTo(204);
        assertThat(get("/v1/onboardingProcedureTemplates/" + tid + "/identityAttributes", MANAGER).body()).hasSize(2);

        // Bulk rules (D52): composite with two children, then an invalid endpoint.
        String dt = docTemplateId(t, "Statutes");
        Map<String, Object> presence = Map.of("ruleType", "DOCUMENT_PRESENCE_CHECK", "name", "present", "description", "p",
                "validSince", "2020-01-01T00:00:00Z", "documentTemplate", Map.of("id", dt));
        Map<String, Object> composite = Map.of("ruleType", "COMPOSITE", "name", "both", "description", "c",
                "validSince", "2020-01-01T00:00:00Z", "active", true, "forApproval", false, "required", true,
                "strategy", "AT_LEAST_ONE", "rules", List.of(presence, Map.of("ruleType", "DOCUMENT_CONTENT_CHECK",
                        "name", "reject", "description", "r", "validSince", "2020-01-01T00:00:00Z",
                        "documentTemplate", Map.of("id", dt), "validationUri", validationUri("/reject"))));
        Res put = call("PUT", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules", MANAGER,
                Map.of("content", List.of(composite)));
        assertThat(put.status()).as(put.raw()).isEqualTo(200);
        assertThat(put.body().path("content").get(0).path("rules")).hasSize(2);
        Res badUri = call("PUT", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules", MANAGER,
                Map.of("content", List.of(contentRule(t, "", false), Map.of("ruleType", "DOCUMENT_CONTENT_CHECK",
                        "name", "evil", "description", "e", "validSince", "2020-01-01T00:00:00Z", "active", true,
                        "forApproval", false, "required", true, "documentTemplate", Map.of("id", dt),
                        "validationUri", "https://evil.example/x"))));
        assertThat(badUri.status()).isEqualTo(400);
        String ruleId = put.body().path("content").get(0).path("id").asString();
        assertThat(call("PUT", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules/" + ruleId, MANAGER,
                Map.of("ruleType", "DOCUMENT_PRESENCE_CHECK", "name", "x", "description", "x",
                        "validSince", "2020-01-01T00:00:00Z", "active", true, "forApproval", false, "required", true,
                        "documentTemplate", Map.of("id", dt))).detail()).isEqualTo("The rule type cannot be modified");

        // A required composite that succeeds through its presence child: request goes to review.
        String a = applicant("kim-it");
        JsonNode r = uploadAll(a, create(a, type, "Composite Org"));
        call("POST", "/v1/onboardingRequests/" + r.path("id").asString() + "/submit", a, null);
        assertThat(status(awaitEvaluation(r.path("id").asString(), a))).isEqualTo("IN_REVIEW");

        // Removing a document template used by a rule is refused (D21).
        Res drop = call("PUT", "/v1/onboardingProcedureTemplates/" + tid, MANAGER, Map.of(
                "participantType", Map.of("id", TYPE_IDS.get(type)), "documentTemplates", List.of(),
                "identityAttributes", List.of(Map.of("code", type)), "expirationTimeframe", 2,
                "expirationTimeframeTimeUnit", "HOUR"));
        assertThat(drop.status()).isEqualTo(409);
    }
}
