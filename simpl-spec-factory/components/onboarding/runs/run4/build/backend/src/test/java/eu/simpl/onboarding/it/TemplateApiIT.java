package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class TemplateApiIT extends IntegrationTestBase {

    private static final String T = "/v1/onboardingProcedureTemplates";

    @Test
    void templateLifecycle() throws Exception {
        JsonNode t = freshTemplate("CONSUMER", "[" + pdfDocTemplate("Passport", true) + "]", 10, "DAY");
        String id = t.get("id").asString();
        assertThat(t.get("documentTemplates").get(0).get("type").asString()).isEqualTo("UPLOAD");
        assertThat(t.get("participantType").get("value").asString()).isEqualTo("CONSUMER");

        String ptId = participantTypeId("CONSUMER");
        Answer dup = post(T, MANAGER, """
                {"participantType":{"id":"%s"},"description":"x","documentTemplates":[],"identityAttributes":[],
                 "expirationTimeframe":1,"expirationTimeframeTimeUnit":"DAY"}""".formatted(ptId));
        assertThat(dup.status()).isEqualTo(409);

        assertThat(get(T + "/" + id, MANAGER).status()).isEqualTo(200);
        assertThat(get(T + "/" + UUID.randomUUID(), MANAGER).status()).isEqualTo(204);
        assertThat(get(T, MANAGER).body().toString()).contains(id);

        String docId = t.get("documentTemplates").get(0).get("id").asString();
        String mime = mimeType("application/pdf");
        Answer upd = put(T + "/" + id, MANAGER, """
                {"description":"Changed","expirationTimeframe":0,"documentTemplates":[
                  {"id":"%s","name":"Passport","description":"Passport copy","mandatory":false,"mimeType":{"id":"%s"}},
                  {"name":"Extra","description":"Extra doc","mandatory":false,"mimeType":{"id":"%s"},"type":"UPLOAD"}]}"""
                .formatted(docId, mime, mime));
        assertThat(upd.status()).isEqualTo(200);
        assertThat(upd.text("description")).isEqualTo("Changed");
        assertThat(upd.body().get("documentTemplates")).hasSize(2);
        assertThat(upd.body().get("expirationTimeframe").asInt()).isZero();

        Answer newWithoutType = put(T + "/" + id, MANAGER, """
                {"documentTemplates":[{"name":"New","description":"d","mandatory":true,"mimeType":{"id":"%s"}}]}"""
                .formatted(mime));
        assertThat(newWithoutType.status()).isEqualTo(400);
        Answer typeChange = put(T + "/" + id, MANAGER, """
                {"documentTemplates":[{"id":"%s","name":"Passport","description":"d","mandatory":true,
                 "mimeType":{"id":"%s"},"type":"EIDAS"}]}""".formatted(docId, mime));
        assertThat(typeChange.status()).isEqualTo(400);
        Answer twoEidas = put(T + "/" + id, MANAGER, """
                {"documentTemplates":[
                  {"name":"E1","description":"d","mandatory":true,"mimeType":{"id":"%s"},"type":"EIDAS"},
                  {"name":"E2","description":"d","mandatory":true,"mimeType":{"id":"%s"},"type":"EIDAS"}]}"""
                .formatted(mime, mime));
        assertThat(twoEidas.status()).isEqualTo(409);
        assertThat(twoEidas.detail()).isEqualTo(
                "There can be only one document template of type eIDAS for each onboarding template");
        assertThat(put(T + "/" + id, MANAGER, "{\"expirationTimeframe\":1001}").status()).isEqualTo(400);
        assertThat(put(T + "/" + id, MANAGER, "{\"expirationTimeframeTimeUnit\":\"WEEK\"}").status()).isEqualTo(400);
        assertThat(put(T + "/" + UUID.randomUUID(), MANAGER, "{}").status()).isEqualTo(404);

        assertThat(put(T + "/" + id + "/identityAttributes", MANAGER, "[{\"code\":\"CONSUMER\"},{\"code\":\"X_1\"}]")
                .status()).isEqualTo(204);
        assertThat(get(T + "/" + id + "/identityAttributes", MANAGER).body()).hasSize(2);
        assertThat(put(T + "/" + id + "/identityAttributes", MANAGER, "[{\"code\":\"bad code!\"}]").status())
                .isEqualTo(400);

        // In use: a request refers to it.
        createRequest(applicant("tpl"), "CONSUMER", "Tpl Org " + UUID.randomUUID());
        assertThat(delete(T + "/" + id, MANAGER).status()).isEqualTo(409);
    }

    @Test
    void templateInputChecks() throws Exception {
        assertThat(post(T, MANAGER, "{}").status()).isEqualTo(400);
        assertThat(post(T, MANAGER, """
                {"participantType":{"id":"%s"},"description":"x","documentTemplates":[],"identityAttributes":[],
                 "expirationTimeframe":1,"expirationTimeframeTimeUnit":"DAY"}""".formatted(UUID.randomUUID()))
                .status()).isEqualTo(400);
        assertThat(post(T, MANAGER, """
                {"participantType":{"value":"CONSUMER"},"description":"x","documentTemplates":[
                 {"name":"bad/name","description":"d","mandatory":true,"mimeType":{"id":"%s"}}],
                 "identityAttributes":[],"expirationTimeframe":1,"expirationTimeframeTimeUnit":"DAY"}"""
                .formatted(mimeType("application/pdf"))).status()).isEqualTo(400);
        assertThat(post(T, MANAGER, """
                {"participantType":{"value":"CONSUMER"},"description":"x","documentTemplates":[
                 {"name":"Doc","description":"d","mandatory":true,"mimeType":{"id":"%s"}}],
                 "identityAttributes":[],"expirationTimeframe":1,"expirationTimeframeTimeUnit":"DAY"}"""
                .formatted(UUID.randomUUID())).status()).isEqualTo(400);
    }

    @Test
    void validationRules() throws Exception {
        String mime = mimeType("application/pdf");
        JsonNode t = freshTemplate("INFRASTRUCTURE_PROVIDER", "[" + pdfDocTemplate("Statute", true) + ","
                + "{\"name\":\"Identity\",\"description\":\"eIDAS\",\"mandatory\":false,\"mimeType\":{\"id\":\""
                + mime + "\"},\"type\":\"EIDAS\"}]", 1000, "YEAR");
        String id = t.get("id").asString();
        String doc = t.get("documentTemplates").get(0).get("id").asString();
        String eidasDoc = t.get("documentTemplates").get(1).get("id").asString();
        String r = T + "/" + id + "/validationRules";

        Answer presence = post(r, MANAGER, """
                {"ruleType":"DOCUMENT_PRESENCE_CHECK","name":"Statute present","description":"d",
                 "validSince":"2024-01-01T00:00:00Z","active":true,"forApproval":false,"required":true,
                 "documentTemplate":{"id":"%s"}}""".formatted(doc));
        assertThat(presence.status()).isEqualTo(201);
        assertThat(presence.body().get("used").asBoolean()).isFalse();
        String presenceId = presence.text("id");

        Answer content = post(r, MANAGER, """
                {"ruleType":"DOCUMENT_CONTENT_CHECK","name":"Statute valid","description":"d",
                 "validSince":"2024-01-01","active":true,"forApproval":true,"required":true,
                 "documentTemplate":{"id":"%s"},"validationUri":"http://stubs:8080/validation"}""".formatted(doc));
        assertThat(content.status()).isEqualTo(201);

        String legalName = eu.simpl.onboarding.service.EidasCatalogue.byName("LegalName").orElseThrow().id().toString();
        Answer eidas = post(r, MANAGER, """
                {"ruleType":"EIDAS","name":"Legal name","description":"d","validSince":"2024-01-01T00:00:00Z",
                 "active":true,"forApproval":false,"required":false,"documentTemplate":{"id":"%s"},
                 "eidasPersonType":"LEGAL_PERSON","eidasAttribute":{"id":"%s"},"eidasAttributeCondition":"CONTAINS",
                 "eidasAttributeValue":"SA"}""".formatted(eidasDoc, legalName));
        assertThat(eidas.status()).isEqualTo(201);
        assertThat(eidas.body().get("eidasAttribute").get("friendlyName").asString()).isEqualTo("LegalName");

        Answer composite = post(r, MANAGER, """
                {"ruleType":"COMPOSITE","name":"Both","description":"d","validSince":"2024-01-01T00:00:00Z",
                 "active":true,"forApproval":false,"required":false,"strategy":"AT_LEAST_ONE","rules":[
                 {"ruleType":"DOCUMENT_PRESENCE_CHECK","name":"c1","description":"d","validSince":"2024-01-01",
                  "documentTemplate":{"id":"%s"}},
                 {"ruleType":"DOCUMENT_PRESENCE_CHECK","name":"c2","description":"d","validSince":"2024-01-01",
                  "documentTemplate":{"id":"%s"}}]}""".formatted(doc, eidasDoc));
        assertThat(composite.status()).isEqualTo(201);
        assertThat(composite.body().get("rules")).hasSize(2);

        // Checks
        assertThat(post(r, MANAGER, """
                {"ruleType":"COMPOSITE","name":"One","description":"d","validSince":"2024-01-01",
                 "active":true,"forApproval":false,"required":false,"strategy":"ALL","rules":[
                 {"ruleType":"DOCUMENT_PRESENCE_CHECK","name":"c1","description":"d","validSince":"2024-01-01",
                  "documentTemplate":{"id":"%s"}}]}""".formatted(doc)).status()).isEqualTo(400);
        assertThat(post(r, MANAGER, """
                {"ruleType":"EIDAS","name":"Wrong doc","description":"d","validSince":"2024-01-01",
                 "active":true,"forApproval":false,"required":false,"documentTemplate":{"id":"%s"},
                 "eidasPersonType":"LEGAL_PERSON","eidasAttribute":{"id":"%s"},"eidasAttributeCondition":"IS_PRESENT"}"""
                .formatted(doc, legalName)).status()).isEqualTo(400);
        assertThat(post(r, MANAGER, """
                {"ruleType":"DOCUMENT_CONTENT_CHECK","name":"No uri","description":"d","validSince":"2024-01-01",
                 "active":true,"forApproval":false,"required":false,"documentTemplate":{"id":"%s"}}"""
                .formatted(doc)).status()).isEqualTo(400);
        assertThat(post(r, MANAGER, """
                {"ruleType":"DOCUMENT_PRESENCE_CHECK","name":"No since","description":"d",
                 "active":true,"forApproval":false,"required":false,"documentTemplate":{"id":"%s"}}"""
                .formatted(doc)).status()).isEqualTo(400);
        assertThat(post(r, MANAGER, "{\"ruleType\":\"NOPE\"}").status()).isEqualTo(400);

        Answer typeChange = put(r + "/" + presenceId, MANAGER, """
                {"ruleType":"EIDAS","name":"x","description":"d","validSince":"2024-01-01","active":true,
                 "forApproval":false,"required":false}""");
        assertThat(typeChange.status()).isEqualTo(400);
        assertThat(typeChange.detail()).isEqualTo("The rule type cannot be modified");

        Answer upd = put(r + "/" + presenceId, MANAGER, """
                {"ruleType":"DOCUMENT_PRESENCE_CHECK","name":"Renamed","description":"d","validSince":"2024-01-01",
                 "validTo":"2099-01-01","active":true,"forApproval":false,"required":true,"documentTemplate":{"id":"%s"}}"""
                .formatted(doc));
        assertThat(upd.status()).isEqualTo(200);
        assertThat(upd.text("name")).isEqualTo("Renamed");

        assertThat(get(r, MANAGER).body().get("content")).hasSize(4);
        assertThat(get(r + "?sort=name,DESC", MANAGER).body().get("content").get(0).get("name").asString())
                .isEqualTo("Statute valid");
        assertThat(get(r + "?sort=bogus", MANAGER).status()).isEqualTo(400);
        assertThat(get(r + "/" + presenceId, MANAGER).text("name")).isEqualTo("Renamed");
        assertThat(get(r + "/" + UUID.randomUUID(), MANAGER).status()).isEqualTo(404);

        // A document template used by a rule cannot be removed.
        assertThat(put(T + "/" + id, MANAGER, "{\"documentTemplates\":[]}").status()).isEqualTo(409);

        // Bulk replace keeps the presence rule (updated) and drops the others.
        Answer bulk = put(r, MANAGER, """
                {"content":[{"id":"%s","ruleType":"DOCUMENT_PRESENCE_CHECK","name":"Kept","description":"d",
                  "validSince":"2024-01-01","active":true,"forApproval":false,"required":true,
                  "documentTemplate":{"id":"%s"}},
                 {"ruleType":"DOCUMENT_PRESENCE_CHECK","name":"Added","description":"d","validSince":"2024-01-01",
                  "active":false,"forApproval":false,"required":false,"documentTemplate":{"id":"%s"}}]}"""
                .formatted(presenceId, doc, doc));
        assertThat(bulk.status()).isEqualTo(200);
        assertThat(bulk.body().get("content")).hasSize(2);
        assertThat(put(r, MANAGER, "{\"content\":[{\"id\":\"" + UUID.randomUUID() + "\"}]}").status()).isEqualTo(400);

        // Used rules can still be deleted (SIMPL-24263).
        createRequest(applicant("rules"), "INFRASTRUCTURE_PROVIDER", "Rules Org " + UUID.randomUUID());
        assertThat(get(r + "/" + presenceId, MANAGER).body().get("used").asBoolean()).isTrue();
        assertThat(delete(r + "/" + presenceId, MANAGER).status()).isEqualTo(204);
        assertThat(delete(r + "/" + presenceId, MANAGER).status()).isEqualTo(404);
        assertThat(get(T + "/" + UUID.randomUUID() + "/validationRules", MANAGER).status()).isEqualTo(404);
    }
}
