package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

/** Templates, rules, mime types and the evaluation of decisions D8, D21, D22, D24. */
class TemplatesAndRulesIT extends IntegrationTestBase {

    private static final String SINCE = "2020-01-01T00:00:00Z";

    private Map<String, Object> rule(String type, String docTemplateId) {
        Map<String, Object> m = new HashMap<>();
        m.put("ruleType", type);
        m.put("name", type + " rule");
        m.put("description", "d");
        m.put("validSince", SINCE);
        m.put("active", true);
        m.put("required", true);
        m.put("forApproval", true);
        if (docTemplateId != null) {
            m.put("documentTemplate", Map.of("id", docTemplateId));
        }
        return m;
    }

    private Map<String, Object> content(String docTemplateId, String path) {
        Map<String, Object> m = rule("DOCUMENT_CONTENT_CHECK", docTemplateId);
        m.put("validationUri", "https://localhost/validation/" + path);
        return m;
    }

    private String rulesPath(JsonNode tpl) {
        return "/v1/onboardingProcedureTemplates/" + tpl.get("id").asString() + "/validationRules";
    }

    @Test
    void templateCrud() throws Exception {
        JsonNode tpl = template("APPLICATION_PROVIDER", List.of(Map.of("code", "CONSUMER")));
        String id = tpl.get("id").asString();
        String path = "/v1/onboardingProcedureTemplates/" + id;
        assertThat(get_(MANAGER, path).status()).isEqualTo(200);
        assertThat(get_(MANAGER, "/v1/onboardingProcedureTemplates/" + UUID.randomUUID())
                        .type())
                .isEqualTo(problem("resourceNotFound"));
        assertThat(get_(APPLICANT1, "/v1/onboardingProcedureTemplates").status())
                .isEqualTo(200);
        assertThat(get_(APPLICANT1, path).status()).isEqualTo(403);

        Map<String, Object> dup = Map.of(
                "participantType",
                Map.of("id", participantTypeId("APPLICATION_PROVIDER")),
                "description",
                "again",
                "expirationTimeframe",
                1,
                "expirationTimeframeTimeUnit",
                "DAY",
                "identityAttributes",
                List.of(),
                "documentTemplates",
                List.of());
        assertThat(post_(MANAGER, "/v1/onboardingProcedureTemplates", dup).type())
                .isEqualTo(problem("duplicateResource"));

        Map<String, Object> bad = new HashMap<>(dup);
        bad.put("expirationTimeframe", 0);
        assertThat(post_(MANAGER, "/v1/onboardingProcedureTemplates", bad).status())
                .isEqualTo(400);
        bad.put("expirationTimeframe", 1);
        bad.put("applicationInstructions", "bad\u0001");
        assertThat(post_(MANAGER, "/v1/onboardingProcedureTemplates", bad).status())
                .isEqualTo(400);

        // PUT: keep the upload slot (type null keeps type), drop the eIDAS slot, blank instructions become absent
        String statutes = docTemplateId(tpl, "Statutes");
        Map<String, Object> slot = new HashMap<>();
        slot.put("id", statutes);
        slot.put("name", "Statutes");
        slot.put("description", "Updated");
        slot.put("mandatory", true);
        slot.put("mimeType", Map.of("id", mimeTypeId("application/pdf")));
        Map<String, Object> update = new HashMap<>();
        update.put("participantType", Map.of("id", participantTypeId("APPLICATION_PROVIDER")));
        update.put("description", "Updated");
        update.put("expirationTimeframe", 7);
        update.put("expirationTimeframeTimeUnit", "YEAR");
        update.put("identityAttributes", List.of(Map.of("code", "DATA_SEARCHER")));
        update.put("documentTemplates", List.of(slot));
        update.put("applicationInstructions", "   ");
        Answer put = call(MANAGER, HttpMethod.PUT, path, update);
        assertThat(put.status()).isEqualTo(200);
        assertThat(put.body().get("documentTemplates").get(0).get("type").asString())
                .isEqualTo("UPLOAD");
        assertThat(put.body().has("applicationInstructions")).isFalse();
        Map<String, Object> newSlot = new HashMap<>(slot);
        newSlot.remove("id");
        newSlot.put("name", "Other");
        update.put("documentTemplates", List.of(slot, newSlot));
        assertThat(call(MANAGER, HttpMethod.PUT, path, update).status()).isEqualTo(400);
        assertThat(call(MANAGER, HttpMethod.PUT, "/v1/onboardingProcedureTemplates/" + UUID.randomUUID(), update)
                        .status())
                .isIn(400, 404);

        assertThat(get_(MANAGER, path + "/identityAttributes")
                        .body()
                        .get(0)
                        .get("code")
                        .asString())
                .isEqualTo("DATA_SEARCHER");
        assertThat(call(MANAGER, HttpMethod.PUT, path + "/identityAttributes", List.of(Map.of("code", "UNKNOWN")))
                        .status())
                .isEqualTo(400);
        assertThat(call(MANAGER, HttpMethod.PUT, path + "/identityAttributes", List.of())
                        .status())
                .isEqualTo(204);

        assertThat(call(MANAGER, HttpMethod.DELETE, path, null).status()).isEqualTo(204);
        assertThat(call(MANAGER, HttpMethod.DELETE, path, null).status()).isEqualTo(404);
    }

    @Test
    void ruleCrudAndValidation() throws Exception {
        JsonNode tpl = template("INFRASTRUCTURE_PROVIDER", List.of());
        String statutes = docTemplateId(tpl, "Statutes");
        String eid = docTemplateId(tpl, "eID");
        String rules = rulesPath(tpl);

        Answer presence = post_(MANAGER, rules, rule("DOCUMENT_PRESENCE_CHECK", statutes));
        assertThat(presence.status()).isEqualTo(201);
        String ruleId = presence.body().get("id").asString();
        assertThat(get_(MANAGER, rules + "/" + ruleId).body().get("name").asString())
                .isEqualTo("DOCUMENT_PRESENCE_CHECK rule");
        assertThat(get_(MANAGER, rules + "/" + UUID.randomUUID()).status()).isEqualTo(404);
        assertThat(get_(MANAGER, "/v1/onboardingProcedureTemplates/" + UUID.randomUUID() + "/validationRules")
                        .status())
                .isEqualTo(404);

        Map<String, Object> changed = rule("DOCUMENT_PRESENCE_CHECK", statutes);
        changed.put("name", "Renamed");
        Answer upd = call(MANAGER, HttpMethod.PUT, rules + "/" + ruleId, changed);
        assertThat(upd.status()).isEqualTo(200);
        assertThat(upd.body().get("name").asString()).isEqualTo("Renamed");

        // invalid rules
        assertThat(post_(MANAGER, rules, content(statutes, "ok")).status()).isEqualTo(201);
        Map<String, Object> http = content(statutes, "ok");
        http.put("validationUri", "http://localhost/validation/ok");
        assertThat(post_(MANAGER, rules, http).status()).isEqualTo(400);
        Map<String, Object> foreign = content(statutes, "ok");
        foreign.put("validationUri", "https://evil.example/validation");
        assertThat(post_(MANAGER, rules, foreign).status()).isEqualTo(400);
        Map<String, Object> interval = rule("DOCUMENT_PRESENCE_CHECK", statutes);
        interval.put("validTo", "2019-01-01T00:00:00Z");
        assertThat(post_(MANAGER, rules, interval).status()).isEqualTo(400);
        assertThat(post_(
                                MANAGER,
                                rules,
                                rule(
                                        "DOCUMENT_PRESENCE_CHECK",
                                        UUID.randomUUID().toString()))
                        .status())
                .isEqualTo(400);
        Map<String, Object> oneChild = rule("COMPOSITE", null);
        oneChild.put("strategy", "ALL");
        oneChild.put("rules", List.of(rule("DOCUMENT_PRESENCE_CHECK", statutes)));
        assertThat(post_(MANAGER, rules, oneChild).status()).isEqualTo(400);
        Map<String, Object> deep = rule("COMPOSITE", null);
        deep.put("strategy", "ALL");
        Map<String, Object> level = deep;
        for (int i = 0; i < 3; i++) {
            Map<String, Object> inner = rule("COMPOSITE", null);
            inner.put("strategy", "ALL");
            inner.put(
                    "rules",
                    List.of(rule("DOCUMENT_PRESENCE_CHECK", statutes), rule("DOCUMENT_PRESENCE_CHECK", statutes)));
            level.put("rules", List.of(inner, rule("DOCUMENT_PRESENCE_CHECK", statutes)));
            level = inner;
        }
        assertThat(post_(MANAGER, rules, deep).status()).isEqualTo(400);

        JsonNode catalogue = get_(MANAGER, "/v1/eidasAttributes").body();
        String family = null;
        for (JsonNode a : catalogue) {
            if ("CurrentFamilyName".equals(a.get("friendlyName").asString())) {
                family = a.get("id").asString();
            }
        }
        Map<String, Object> eidas = rule("EIDAS", eid);
        eidas.put("eidasPersonType", "NATURAL_PERSON");
        eidas.put("eidasAttribute", Map.of("id", family));
        eidas.put("eidasAttributeCondition", "CONTAINS");
        eidas.put("eidasAttributeValue", "Test");
        assertThat(post_(MANAGER, rules, eidas).status()).isEqualTo(201);
        Map<String, Object> unknownAttr = new HashMap<>(eidas);
        unknownAttr.put("eidasAttribute", Map.of("id", UUID.randomUUID().toString()));
        assertThat(post_(MANAGER, rules, unknownAttr).status()).isEqualTo(400);

        // bulk PUT: update one, create one
        Map<String, Object> bulkUpdate = rule("DOCUMENT_PRESENCE_CHECK", statutes);
        bulkUpdate.put("id", ruleId);
        bulkUpdate.put("name", "Bulk");
        Answer bulk = call(
                MANAGER,
                HttpMethod.PUT,
                rules,
                Map.of("content", List.of(bulkUpdate, rule("DOCUMENT_PRESENCE_CHECK", statutes))));
        assertThat(bulk.status()).isEqualTo(200);
        assertThat(get_(MANAGER, rules).body().get("content").size()).isGreaterThanOrEqualTo(3);

        // a document template used by a rule cannot be removed
        Map<String, Object> update = new HashMap<>();
        update.put("participantType", Map.of("id", participantTypeId("INFRASTRUCTURE_PROVIDER")));
        update.put("description", "x");
        update.put("expirationTimeframe", 1);
        update.put("expirationTimeframeTimeUnit", "DAY");
        update.put("identityAttributes", List.of());
        update.put("documentTemplates", List.of());
        assertThat(call(
                                MANAGER,
                                HttpMethod.PUT,
                                "/v1/onboardingProcedureTemplates/"
                                        + tpl.get("id").asString(),
                                update)
                        .type())
                .isEqualTo(problem("resourceInUse"));

        // a rule snapshotted into a request is used
        createRequest(newUser("snap"), "Snap " + UUID.randomUUID(), "INFRASTRUCTURE_PROVIDER");
        Answer inUse = call(MANAGER, HttpMethod.DELETE, rules + "/" + ruleId, null);
        assertThat(inUse.type()).isEqualTo(problem("resourceInUse"));
        assertThat(get_(MANAGER, rules + "/" + ruleId).body().get("used").asBoolean())
                .isTrue();
        Answer later = post_(MANAGER, rules, rule("DOCUMENT_PRESENCE_CHECK", statutes));
        assertThat(call(
                                MANAGER,
                                HttpMethod.DELETE,
                                rules + "/" + later.body().get("id").asString(),
                                null)
                        .status())
                .isEqualTo(204);
        assertThat(call(MANAGER, HttpMethod.DELETE, rules + "/" + UUID.randomUUID(), null)
                        .status())
                .isEqualTo(404);
    }

    @Test
    void evaluationOutcomes() throws Exception {
        // content check SUCCESS + forApproval + identity attribute -> automatic approval
        assertThat(evaluate("ok", List.of(Map.of("code", "DATA_PROVIDER")), true))
                .isEqualTo("APPROVED");
        // required content check REJECTED -> returned for correction
        assertThat(evaluate("reject", List.of(Map.of("code", "DATA_PROVIDER")), true))
                .isEqualTo("IN_PROGRESS");
        // FAULT -> review, then retry the FAULT rules
        assertThat(evaluate("fault", List.of(), true)).isEqualTo("IN_REVIEW");
        assertThat(evaluate("garbage", List.of(), false)).isEqualTo("IN_REVIEW");
    }

    private String evaluate(String path, List<Map<String, Object>> attributes, boolean required) throws Exception {
        JsonNode tpl = template("DATA_PROVIDER", attributes);
        String statutes = docTemplateId(tpl, "Statutes");
        Map<String, Object> rule = content(statutes, path);
        rule.put("required", required);
        assertThat(post_(MANAGER, rulesPath(tpl), rule).status()).isEqualTo(201);
        Map<String, Object> composite = rule("COMPOSITE", null);
        composite.put("strategy", "AT_LEAST_ONE");
        composite.put("required", false);
        composite.put("forApproval", false);
        composite.put("rules", List.of(rule("DOCUMENT_PRESENCE_CHECK", statutes), content(statutes, "reject")));
        assertThat(post_(MANAGER, rulesPath(tpl), composite).status()).isEqualTo(201);

        User a = new User(UUID.randomUUID().toString(), "ev", List.of("APPLICANT"), null);
        JsonNode r = createRequest(a, "Eval " + UUID.randomUUID(), "DATA_PROVIDER");
        String id = r.get("id").asString();
        upload(a, id, documentId(r, "Statutes"), PDF);
        Answer submitted = post_(a, "/v1/onboardingRequests/" + id + "/submit", null);
        assertThat(submitted.status()).isEqualTo(200);
        JsonNode done = awaitStatus(a, id, s -> !s.equals("EVALUATING"));
        if ("fault".equals(path)) {
            STUBS.stubFor(com.github.tomakehurst.wiremock.client.WireMock.post(
                            com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching("/validation/fault.*"))
                    .atPriority(1)
                    .willReturn(com.github.tomakehurst.wiremock.client.WireMock.okJson(
                            "{\"outcome\":\"SUCCESS\",\"remarks\":[]}")));
            assertThat(post_(NOTARY, "/v1/onboardingRequests/" + id + "/evaluateFaultRules", null)
                            .status())
                    .isEqualTo(204);
            JsonNode retried = awaitStatus(a, id, s -> !s.equals("EVALUATING"));
            assertThat(status(retried)).isEqualTo("IN_REVIEW");
        }
        return status(done);
    }

    @Test
    void mimeTypes() throws Exception {
        String value = "application/x-test-" + UUID.randomUUID().toString().substring(0, 8);
        Answer created = post_(MANAGER, "/v1/mimeTypes", Map.of("value", value, "description", "Test type"));
        assertThat(created.status()).isEqualTo(201);
        String id = created.body().get("id").asString();
        assertThat(post_(NOTARY, "/v1/mimeTypes", Map.of("value", "a/b", "description", "x"))
                        .status())
                .isEqualTo(403);
        assertThat(post_(MANAGER, "/v1/mimeTypes", Map.of("value", "not a mime", "description", "x"))
                        .status())
                .isEqualTo(400);
        assertThat(get_(NOTARY, "/v1/mimeTypes/" + id).status()).isEqualTo(200);
        assertThat(get_(MANAGER, "/v1/mimeTypes/" + UUID.randomUUID()).status()).isEqualTo(404);
        Answer upd = call(MANAGER, HttpMethod.PUT, "/v1/mimeTypes/" + id, Map.of("description", "Changed"));
        assertThat(upd.status()).isEqualTo(200);
        assertThat(upd.body().get("description").asString()).isEqualTo("Changed");
        assertThat(get_(MANAGER, "/v1/mimeTypes/supported").status()).isEqualTo(200);
        assertThat(get_(MANAGER, "/v1/mimeTypes?size=101").status()).isEqualTo(400);
        assertThat(call(MANAGER, HttpMethod.DELETE, "/v1/mimeTypes/" + mimeTypeId("application/pdf"), null)
                        .type())
                .isIn(problem("resourceInUse"), null);
        assertThat(call(MANAGER, HttpMethod.DELETE, "/v1/mimeTypes/" + id, null).status())
                .isEqualTo(204);
        assertThat(call(MANAGER, HttpMethod.DELETE, "/v1/mimeTypes/" + id, null).status())
                .isEqualTo(404);
    }
}
