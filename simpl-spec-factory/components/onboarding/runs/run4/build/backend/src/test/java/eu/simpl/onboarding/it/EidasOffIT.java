package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

/** D68: with eIDAS switched off, eIDAS rules, document templates and attributes answer 403. */
@TestPropertySource(properties = "eidas.enabled=false")
class EidasOffIT extends IntegrationTestBase {

    @Test
    void eidasFeaturesAreForbidden() throws Exception {
        Answer attrs = get("/v1/eidasAttributes", MANAGER);
        assertThat(attrs.status()).isEqualTo(403);
        assertThat(attrs.detail()).isEqualTo("eIDAS Login feature disabled");
        assertThat(attrs.type()).isEqualTo("urn:problem-type:simpl:forbidden");

        String mime = mimeType("application/pdf");
        Answer tpl = post("/v1/onboardingProcedureTemplates", MANAGER, """
                {"participantType":{"value":"CONSUMER"},"description":"x","documentTemplates":[
                 {"name":"Id","description":"d","mandatory":true,"mimeType":{"id":"%s"},"type":"EIDAS"}],
                 "identityAttributes":[],"expirationTimeframe":1,"expirationTimeframeTimeUnit":"DAY"}""".formatted(mime));
        assertThat(tpl.status()).isEqualTo(403);

        String templateId = freshTemplate("CONSUMER", "[" + pdfDocTemplate("Doc", true) + "]", 10, "DAY")
                .get("id").asString();
        Answer rule = post("/v1/onboardingProcedureTemplates/" + templateId + "/validationRules", MANAGER, """
                {"ruleType":"EIDAS","name":"x","description":"d","validSince":"2024-01-01","active":true,
                 "forApproval":false,"required":false,"documentTemplate":{"id":"%s"}}""".formatted(UUID.randomUUID()));
        assertThat(rule.status()).isEqualTo(403);
        assertThat(rule.detail()).isEqualTo("eIDAS Login feature disabled");
    }
}
