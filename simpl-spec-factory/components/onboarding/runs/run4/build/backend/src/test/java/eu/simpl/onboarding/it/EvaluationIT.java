package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

import eu.simpl.onboarding.client.Clients;
import eu.simpl.onboarding.service.EidasCatalogue;
import eu.simpl.onboarding.web.Dtos.RemarkDto;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class EvaluationIT extends IntegrationTestBase {

    private static final String R = "/v1/onboardingRequests/";
    private String templateId;
    private String docId;
    private String eidasDocId;

    @BeforeEach
    void template() throws Exception {
        reset(clients);
        String mime = mimeType("application/pdf");
        JsonNode t = freshTemplate("APPLICATION_PROVIDER", "[" + pdfDocTemplate("Statute", true) + ","
                + "{\"name\":\"Identity\",\"description\":\"eIDAS\",\"mandatory\":false,\"mimeType\":{\"id\":\""
                + mime + "\"},\"type\":\"EIDAS\"}]", 1000, "YEAR");
        templateId = t.get("id").asString();
        docId = t.get("documentTemplates").get(0).get("id").asString();
        eidasDocId = t.get("documentTemplates").get(1).get("id").asString();
    }

    private void rules(String json) throws Exception {
        Answer a = put("/v1/onboardingProcedureTemplates/" + templateId + "/validationRules", MANAGER,
                "{\"content\":[" + json + "]}");
        assertThat(a.status()).as(a.toString()).isEqualTo(200);
    }

    private String content(boolean required, boolean forApproval) {
        return """
                {"ruleType":"DOCUMENT_CONTENT_CHECK","name":"Content","description":"d","validSince":"2024-01-01",
                 "active":true,"forApproval":%s,"required":%s,"documentTemplate":{"id":"%s"},
                 "validationUri":"http://validator.test"}""".formatted(forApproval, required, docId);
    }

    @Test
    void allSuccessWithForApprovalApprovesAutomatically() throws Exception {
        rules(content(true, true));
        when(clients.validate(anyString(), any(), any())).thenReturn(new Clients.ValidationOutcome("SUCCESS", List.of()));
        when(clients.createParticipant(anyString(), anyString(), any(), anyString())).thenReturn(UUID.randomUUID());
        String a = applicant("auto");
        JsonNode r = createRequest(a, "APPLICATION_PROVIDER", "Auto " + UUID.randomUUID());
        assertThat(r.get("documents").get(0).get("ruleExecutions").get(0).get("status").asString())
                .isEqualTo("NOT_EXECUTED");
        upload(a, r, 0, PDF_BASE64);
        post(R + r.get("id").asString() + "/submit", a, null);
        JsonNode done = waitFor(r.get("id").asString(), a, n -> status(n).equals("APPROVED"));
        assertThat(done.get("participantId")).isNotNull();
        assertThat(done.get("documents").get(0).get("ruleExecutions").get(0).get("status").asString())
                .isEqualTo("SUCCESS");
    }

    @Test
    void requiredRejectedGoesBackToTheApplicant() throws Exception {
        rules(content(true, false));
        when(clients.validate(anyString(), any(), any())).thenReturn(new Clients.ValidationOutcome("REJECTED",
                List.of(new RemarkDto("DOC_FORMAT_INVALID", "The document format is invalid.", null))));
        String a = applicant("rejected");
        JsonNode r = createRequest(a, "APPLICATION_PROVIDER", "Rej " + UUID.randomUUID());
        upload(a, r, 0, PDF_BASE64);
        post(R + r.get("id").asString() + "/submit", a, null);
        JsonNode back = waitFor(r.get("id").asString(), a, n -> status(n).equals("IN_PROGRESS")
                && n.get("documents").get(0).get("ruleExecutions").get(0).get("status").asString().equals("REJECTED"));
        JsonNode remark = back.get("documents").get(0).get("ruleExecutions").get(0).get("remarks").get(0);
        assertThat(remark.get("code").asString()).isEqualTo("DOC_FORMAT_INVALID");
        assertThat(remark.get("ruleName").asString()).isEqualTo("Content");

        // Re-submit without a new document: REJECTED is not re-run (D8), so it goes back again.
        post(R + r.get("id").asString() + "/submit", a, null);
        waitFor(r.get("id").asString(), a, n -> status(n).equals("IN_PROGRESS"));
    }

    @Test
    void faultGoesToReviewAndCanBeReRun() throws Exception {
        rules(content(true, false));
        when(clients.validate(anyString(), any(), any())).thenReturn(new Clients.ValidationOutcome("FAULT",
                List.of(new RemarkDto("VALIDATION_FAULT", "down", null))));
        String a = applicant("fault");
        JsonNode r = createRequest(a, "APPLICATION_PROVIDER", "Fault " + UUID.randomUUID());
        String id = r.get("id").asString();
        upload(a, r, 0, PDF_BASE64);
        post(R + id + "/submit", a, null);
        waitFor(id, a, n -> status(n).equals("IN_REVIEW"));

        when(clients.validate(anyString(), any(), any())).thenReturn(new Clients.ValidationOutcome("SUCCESS", List.of()));
        assertThat(post(R + id + "/evaluateFaultRules", NOTARY, null).status()).isEqualTo(204);
        JsonNode after = waitFor(id, a, n -> status(n).equals("IN_REVIEW")
                && n.get("documents").get(0).get("ruleExecutions").get(0).get("status").asString().equals("SUCCESS"));
        assertThat(after).isNotNull();
        Answer none = post(R + id + "/evaluateFaultRules", NOTARY, null);
        assertThat(none.status()).isEqualTo(400);
        assertThat(none.detail()).isEqualTo("Validation rule executions in FAULT status not found");
    }

    @Test
    void presenceCompositeAndEidasRules() throws Exception {
        String legalName = EidasCatalogue.byName("LegalName").orElseThrow().id().toString();
        String personId = EidasCatalogue.byName("PersonIdentifier").orElseThrow().id().toString();
        rules("""
                {"ruleType":"DOCUMENT_PRESENCE_CHECK","name":"Presence","description":"d","validSince":"2024-01-01",
                 "active":true,"forApproval":false,"required":true,"documentTemplate":{"id":"%s"}},
                {"ruleType":"EIDAS","name":"Legal name","description":"d","validSince":"2024-01-01",
                 "active":true,"forApproval":false,"required":true,"documentTemplate":{"id":"%s"},
                 "eidasPersonType":"LEGAL_PERSON","eidasAttribute":{"id":"%s"},"eidasAttributeCondition":"CONTAINS",
                 "eidasAttributeValue":"SA"},
                {"ruleType":"COMPOSITE","name":"Any","description":"d","validSince":"2024-01-01","active":true,
                 "forApproval":true,"required":false,"strategy":"AT_LEAST_ONE","rules":[
                  {"ruleType":"EIDAS","name":"Person","description":"d","validSince":"2024-01-01",
                   "documentTemplate":{"id":"%s"},"eidasPersonType":"NATURAL_PERSON","eidasAttribute":{"id":"%s"},
                   "eidasAttributeCondition":"IS_PRESENT"},
                  {"ruleType":"DOCUMENT_PRESENCE_CHECK","name":"Statute","description":"d","validSince":"2024-01-01",
                   "documentTemplate":{"id":"%s"}}]},
                {"ruleType":"DOCUMENT_PRESENCE_CHECK","name":"Inactive","description":"d","validSince":"2024-01-01",
                 "active":false,"forApproval":false,"required":true,"documentTemplate":{"id":"%s"}}"""
                .formatted(docId, eidasDocId, legalName, eidasDocId, personId, docId, eidasDocId));
        when(clients.createParticipant(anyString(), anyString(), any(), anyString())).thenReturn(UUID.randomUUID());
        when(clients.eidasAttributes(anyString())).thenReturn(List.of(
                new Clients.EidasValue("http://eidas.europa.eu/attributes/legalperson/LegalName", "LegalName",
                        "Example SA"),
                new Clients.EidasValue(null, "PersonIdentifier", "BE/BE/1")));

        String eidasUser = token("eidas-" + UUID.randomUUID(), "eidas1", List.of("APPLICANT"), "eidas");
        JsonNode r = createRequest(eidasUser, "APPLICATION_PROVIDER", "Eidas " + UUID.randomUUID());
        String id = r.get("id").asString();
        String slot = r.get("documents").get(1).get("id").asString();
        String statuteSlot = r.get("documents").get(0).get("id").asString();
        assertThat(r.get("documents").get(1).get("type").asString()).isEqualTo("EIDAS");

        // read before fetching: empty; on an UPLOAD slot: 400
        assertThat(get(R + id + "/documents/" + slot + "/eidasAttributes", eidasUser).body()).isEmpty();
        Answer notEidas = get(R + id + "/documents/" + statuteSlot + "/eidasAttributes", eidasUser);
        assertThat(notEidas.status()).isEqualTo(400);
        assertThat(notEidas.detail()).isEqualTo("eIDAS attributes are available only on documents of type eIDAS");
        Answer fetchWrongDoc = post(R + id + "/documents/" + statuteSlot + "/eidasAttributes", eidasUser, null);
        assertThat(fetchWrongDoc.status()).isEqualTo(400);
        assertThat(fetchWrongDoc.text("title")).isEqualTo("This operation is allowed only on a document of type eIDAS");

        // a non-eIDAS login cannot fetch
        String plain = applicant("plain");
        JsonNode other = createRequest(plain, "APPLICATION_PROVIDER", "Plain " + UUID.randomUUID());
        Answer wrongLogin = post(R + other.get("id").asString() + "/documents/"
                + other.get("documents").get(1).get("id").asString() + "/eidasAttributes", plain, null);
        assertThat(wrongLogin.status()).isEqualTo(409);
        assertThat(wrongLogin.text("title")).isEqualTo("Only users authenticated via eIDAS can upload this document");

        assertThat(post(R + id + "/documents/" + slot + "/eidasAttributes", eidasUser, null).status()).isEqualTo(204);
        Answer attrs = get(R + id + "/documents/" + slot + "/eidasAttributes", NOTARY);
        assertThat(attrs.body().toString()).contains("Example SA", "LEGAL_PERSON");

        // Presence rule rejects while the statute is missing; statute is mandatory, so upload it first.
        upload(eidasUser, r, 0, PDF_BASE64);
        post(R + id + "/submit", eidasUser, null);
        JsonNode done = waitFor(id, eidasUser, n -> status(n).equals("APPROVED"));
        assertThat(done.get("documents").get(1).get("ruleExecutions")).isNotEmpty();
    }
}
