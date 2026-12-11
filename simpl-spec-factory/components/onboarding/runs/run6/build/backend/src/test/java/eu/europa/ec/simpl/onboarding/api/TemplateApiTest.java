package eu.europa.ec.simpl.onboarding.api;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.onboarding.support.IntegrationTest;
import eu.europa.ec.simpl.onboarding.support.Tokens;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

class TemplateApiTest extends IntegrationTest {

    private static final String T = "/v1/onboardingProcedureTemplates";

    private void dropTemplate(java.util.UUID type) throws Exception {
        for (JsonNode t : get(T, Tokens.manager())) {
            if (t.get("participantType").get("id").asString().equals(type.toString())) {
                String id = t.get("id").asString();
                callJson(
                        HttpMethod.PUT,
                        T + "/" + id + "/validationRules",
                        Tokens.manager(),
                        Map.of("content", List.of()),
                        200);
                call(HttpMethod.DELETE, T + "/" + id, Tokens.manager(), null, 204);
            }
        }
    }

    @Test
    void templateCrud() throws Exception {
        dropTemplate(INFRA_PROVIDER);
        var body = templateBody(INFRA_PROVIDER, doc("Statute", true, null), doc("eIDAS", false, "EIDAS"));
        JsonNode t = callJson(HttpMethod.POST, T, Tokens.manager(), body, 201);
        String id = t.get("id").asString();
        assertThat(t.get("documentTemplates").get(0).get("type").asString()).isEqualTo("UPLOAD");
        assertThat(t.get("applicationInstructions").asString()).isEqualTo("Read me");
        callJson(HttpMethod.POST, T, Tokens.manager(), body, 409);
        assertThat(get(T + "/" + id, Tokens.manager()).get("id").asString()).isEqualTo(id);
        call(HttpMethod.GET, T + "/00000000-0000-0000-0000-000000000000", Tokens.manager(), null, 204);

        // PUT: type change refused (REG-004), type null on existing keeps it, null on a new one refused
        var docs = new ArrayList<Map<String, Object>>();
        var d0 = new LinkedHashMap<>(doc("Statute", true, "EIDAS"));
        d0.put("id", t.get("documentTemplates").get(0).get("id").asString());
        docs.add(d0);
        var put = new LinkedHashMap<>(templateBody(INFRA_PROVIDER));
        put.put("documentTemplates", docs);
        JsonNode immutable = callJson(HttpMethod.PUT, T + "/" + id, Tokens.manager(), put, 400);
        assertThat(immutable.get("detail").asString()).isEqualTo("The document template type cannot be updated");
        d0.remove("type");
        var d1 = new LinkedHashMap<>(doc("New", false, null));
        docs.add(d1);
        callJson(HttpMethod.PUT, T + "/" + id, Tokens.manager(), put, 400);
        d1.put("type", "UPLOAD");
        put.remove("applicationInstructions");
        JsonNode updated = callJson(HttpMethod.PUT, T + "/" + id, Tokens.manager(), put, 200);
        assertThat(updated.get("documentTemplates")).hasSize(2);
        assertThat(updated.get("documentTemplates").get(0).get("type").asString())
                .isEqualTo("UPLOAD");
        assertThat(updated.has("applicationInstructions")).isFalse();
        callJson(HttpMethod.PUT, T + "/00000000-0000-0000-0000-000000000000", Tokens.manager(), put, 404);

        // two eIDAS documents
        JsonNode two = callJson(
                HttpMethod.PUT,
                T + "/" + id,
                Tokens.manager(),
                templateBody(INFRA_PROVIDER, doc("A", true, "EIDAS"), doc("B", true, "EIDAS")),
                409);
        assertThat(two.get("detail").asString()).contains("only one document template of type eIDAS");

        // identity attributes
        callJson(
                HttpMethod.PUT,
                T + "/" + id + "/identityAttributes",
                Tokens.manager(),
                List.of(Map.of("code", "X1"), Map.of("code", "X2"), Map.of("code", "X1")),
                204);
        assertThat(get(T + "/" + id + "/identityAttributes", Tokens.manager())).hasSize(2);
        callJson(HttpMethod.PUT, T + "/" + id + "/identityAttributes", Tokens.manager(), List.of(Map.of()), 400);
        // SIMPL-7928/AC4, D5: a code that is not a string fails the schema
        callJson(
                HttpMethod.PUT,
                T + "/" + id + "/identityAttributes",
                Tokens.manager(),
                List.of(Map.of("code", 1)),
                400);
        callJson(
                HttpMethod.GET,
                T + "/00000000-0000-0000-0000-000000000000/identityAttributes",
                Tokens.manager(),
                null,
                404);

        // a request blocks deletion
        String app = Tokens.applicant(unique("tpl"));
        createRequest(app, INFRA_PROVIDER, unique("Org"));
        callJson(HttpMethod.DELETE, T + "/" + id, Tokens.manager(), null, 409);
        callJson(HttpMethod.DELETE, T + "/00000000-0000-0000-0000-000000000000", Tokens.manager(), null, 404);
    }

    @Test
    void templateBodyChecks() throws Exception {
        var noAttrs = new LinkedHashMap<>(templateBody(INFRA_PROVIDER, doc("A", true, null)));
        noAttrs.remove("identityAttributes");
        callJson(HttpMethod.POST, T, Tokens.manager(), noAttrs, 400);
        var badType = templateBody(java.util.UUID.randomUUID(), doc("A", true, null));
        callJson(HttpMethod.POST, T, Tokens.manager(), badType, 400);
        callJson(HttpMethod.POST, T, Tokens.manager(), templateBody(INFRA_PROVIDER, doc("bad/name", true, null)), 400);
        var badMime = new LinkedHashMap<>(doc("A", true, null));
        badMime.put("mimeType", Map.of("id", "00000000-0000-0000-0000-000000000000"));
        callJson(HttpMethod.POST, T, Tokens.manager(), templateBody(INFRA_PROVIDER, badMime), 400);
        var tf = new LinkedHashMap<>(templateBody(INFRA_PROVIDER));
        tf.put("expirationTimeframe", 1001);
        callJson(HttpMethod.POST, T, Tokens.manager(), tf, 400);
        callJson(HttpMethod.POST, T, Tokens.manager(), "{\"expirationTimeframe\":\"ten\"}", 400);
        var noMandatory = new LinkedHashMap<>(doc("A", true, null));
        noMandatory.remove("mandatory");
        callJson(HttpMethod.POST, T, Tokens.manager(), templateBody(INFRA_PROVIDER, noMandatory), 400);
        var nul = new LinkedHashMap<>(templateBody(INFRA_PROVIDER));
        nul.put("description", "bad\u0000text");
        callJson(HttpMethod.POST, T, Tokens.manager(), nul, 400);
    }

    @Test
    void validationRules() throws Exception {
        JsonNode t = ensureTemplate(DATA_PROVIDER, doc("Statute", true, "UPLOAD"), doc("eIDAS", false, "EIDAS"));
        String id = t.get("id").asString();
        String r = T + "/" + id + "/validationRules";
        callJson(HttpMethod.PUT, r, Tokens.manager(), Map.of("content", List.of()), 200);
        String upload = t.get("documentTemplates").get(0).get("id").asString();
        String eidas = t.get("documentTemplates").get(1).get("id").asString();

        JsonNode presence = callJson(HttpMethod.POST, r, Tokens.manager(), presence(upload), 201);
        String pid = presence.get("id").asString();
        assertThat(presence.get("used").asBoolean()).isFalse();
        // SIMPL-7924/AC4: a second presence rule on the same document template is allowed (no duplicate check)
        String second = callJson(HttpMethod.POST, r, Tokens.manager(), presence(upload), 201)
                .get("id")
                .asString();
        callJson(HttpMethod.DELETE, r + "/" + second, Tokens.manager(), null, 204);
        JsonNode content = callJson(HttpMethod.POST, r, Tokens.manager(), content(upload, validatorUri()), 201);
        callJson(HttpMethod.POST, r, Tokens.manager(), content(upload, "ftp://x"), 400);
        JsonNode eid = callJson(HttpMethod.POST, r, Tokens.manager(), eidasRule(eidas, "CONTAINS", "IT"), 201);
        assertThat(eid.get("eidasAttribute").get("friendlyName").asString()).isEqualTo("CountryOfResidence");
        callJson(HttpMethod.POST, r, Tokens.manager(), eidasRule(upload, "IS_PRESENT", null), 400);
        callJson(HttpMethod.POST, r, Tokens.manager(), eidasRule(eidas, "CONTAINS", null), 400);
        var composite = rule("COMPOSITE", "Both");
        composite.put("strategy", "AT_LEAST_ONE");
        composite.put("rules", List.of(child(presence(upload)), child(content(upload, validatorUri()))));
        JsonNode comp = callJson(HttpMethod.POST, r, Tokens.manager(), composite, 201);
        assertThat(comp.get("rules")).hasSize(2);
        composite.put("rules", List.of(child(presence(upload))));
        callJson(HttpMethod.POST, r, Tokens.manager(), composite, 400);
        var badDates = presence(upload);
        badDates.put("validTo", "2000-01-01T00:00:00Z");
        callJson(HttpMethod.POST, r, Tokens.manager(), badDates, 400);
        var unknownDoc = presence("00000000-0000-0000-0000-000000000000");
        callJson(HttpMethod.POST, r, Tokens.manager(), unknownDoc, 400);
        callJson(
                HttpMethod.POST,
                T + "/00000000-0000-0000-0000-000000000000/validationRules",
                Tokens.manager(),
                presence(upload),
                404);

        assertThat(get(r + "?sort=name,desc", Tokens.manager()).get("content")).hasSize(4);
        get(
                r
                        + "?sort=creationTimestamp&sort=ruleType,asc&sort=validSince&sort=validTo&sort=updateTimestamp&sort=id",
                Tokens.manager());
        assertThat(get(r + "/" + pid, Tokens.manager()).get("ruleType").asString())
                .isEqualTo("DOCUMENT_PRESENCE_CHECK");
        callJson(HttpMethod.GET, r + "/00000000-0000-0000-0000-000000000000", Tokens.manager(), null, 404);

        // single PUT: type change refused (REG-019)
        JsonNode typeChange =
                callJson(HttpMethod.PUT, r + "/" + pid, Tokens.manager(), content(upload, validatorUri()), 400);
        assertThat(typeChange.get("detail").asString()).isEqualTo("The rule type cannot be modified");
        var renamed = presence(upload);
        renamed.put("name", "Renamed");
        assertThat(callJson(HttpMethod.PUT, r + "/" + pid, Tokens.manager(), renamed, 200)
                        .get("name")
                        .asString())
                .isEqualTo("Renamed");

        // removing a document template a rule uses answers 422
        JsonNode inUse = callJson(HttpMethod.PUT, T + "/" + id, Tokens.manager(), templateBody(DATA_PROVIDER), 422);
        assertThat(inUse.get("detail").asString()).contains("linked to validation rules");

        // bulk PUT replaces the list (REG-001)
        var keep = presence(upload);
        keep.put("id", pid);
        JsonNode replaced = callJson(HttpMethod.PUT, r, Tokens.manager(), Map.of("content", List.of(keep)), 200);
        assertThat(replaced.get("content")).hasSize(1);
        var wrongType = content(upload, validatorUri());
        wrongType.put("id", pid);
        callJson(HttpMethod.PUT, r, Tokens.manager(), Map.of("content", List.of(wrongType)), 400);
        callJson(HttpMethod.DELETE, r + "/" + pid, Tokens.manager(), null, 204);
        callJson(HttpMethod.DELETE, r + "/" + pid, Tokens.manager(), null, 404);
        callJson(HttpMethod.GET, r + "?sort=bogus", Tokens.manager(), null, 400);
        assertThat(content.get("validationUri").asString()).isEqualTo(validatorUri());
    }

    static LinkedHashMap<String, Object> rule(String type, String name) {
        var m = new LinkedHashMap<String, Object>();
        m.put("ruleType", type);
        m.put("name", name);
        m.put("description", name + " rule");
        m.put("validSince", "2020-01-01T00:00:00Z");
        m.put("active", true);
        m.put("required", true);
        return m;
    }

    static LinkedHashMap<String, Object> presence(String docTemplate) {
        var m = rule("DOCUMENT_PRESENCE_CHECK", "Presence");
        m.put("documentTemplate", Map.of("id", docTemplate));
        return m;
    }

    static LinkedHashMap<String, Object> content(String docTemplate, String uri) {
        var m = rule("DOCUMENT_CONTENT_CHECK", "Content");
        m.put("documentTemplate", Map.of("id", docTemplate));
        m.put("validationUri", uri);
        return m;
    }

    static LinkedHashMap<String, Object> eidasRule(String docTemplate, String condition, String value) {
        var m = rule("EIDAS", "Country");
        m.put("documentTemplate", Map.of("id", docTemplate));
        m.put("eidasPersonType", "NATURAL_PERSON");
        m.put("eidasAttribute", Map.of("id", "7e1d0c2a-5b3f-4e6a-9d1c-0eda5a7a0010"));
        m.put("eidasAttributeCondition", condition);
        if (value != null) {
            m.put("eidasAttributeValue", value);
        }
        return m;
    }

    static Map<String, Object> child(Map<String, Object> rule) {
        var m = new LinkedHashMap<>(rule);
        m.remove("validSince");
        return m;
    }
}
