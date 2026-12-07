package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Reference data, MIME types, templates and validation rules managed by the T2IAA_M role. */
class ManagementIT extends IntegrationTestBase {

    @Test
    void mimeTypeCrudAndUniqueness() {
        String value = "application/x-it-" + run;
        Answer created = call("POST", "/v1/mimeTypes", MANAGER, Map.of("value", value, "description", "IT"));
        assertThat(created.status()).isEqualTo(201);
        String id = created.body().path("id").asString();
        Answer dup = call("POST", "/v1/mimeTypes", MANAGER, Map.of("value", value.toUpperCase(), "description", "x"));
        assertThat(dup.status()).isEqualTo(409);
        assertThat(call("GET", "/v1/mimeTypes/" + id, MANAGER, null).status()).isEqualTo(200);
        Answer updated =
                call("PUT", "/v1/mimeTypes/" + id, MANAGER, Map.of("id", id, "value", value, "description", "Changed"));
        assertThat(updated.status()).isEqualTo(200);
        assertThat(updated.body().path("description").asString()).isEqualTo("Changed");
        Answer mismatch = call(
                "PUT",
                "/v1/mimeTypes/" + id,
                MANAGER,
                Map.of("id", java.util.UUID.randomUUID().toString(), "value", value, "description", "x"));
        assertThat(mismatch.status()).isEqualTo(400);
        Answer search = call("GET", "/v1/mimeTypes?value=" + run + "&sort=value,DESC", MANAGER, null);
        assertThat(search.body().path("content").findValuesAsString("id")).contains(id);
        assertThat(call("DELETE", "/v1/mimeTypes/" + id, MANAGER, null).status())
                .isBetween(200, 204);
        assertThat(call("GET", "/v1/mimeTypes/" + id, MANAGER, null).status()).isEqualTo(404);
        assertThat(call("GET", "/v1/mimeTypes/not-a-uuid", MANAGER, null).status())
                .isEqualTo(400);
    }

    @Test
    void supportedMimeTypesAndReferenceLists() {
        Answer supported = call("GET", "/v1/mimeTypes/supported?search=pdf", MANAGER, null);
        assertThat(supported.status()).isEqualTo(200);
        assertThat(supported.raw().body()).contains("application/pdf");
        assertThat(call("GET", "/v1/participantTypes", APPLICANT, null).body().size())
                .isGreaterThan(0);
        assertThat(call("GET", "/v1/onboardingStatus", APPLICANT, null).status())
                .isEqualTo(200);
        assertThat(call("GET", "/v1/eidasAttributes", MANAGER, null).body().size())
                .isGreaterThan(10);
        assertThat(call("GET", "/v1/info/version", null, null).status()).isIn(200, 401);
    }

    @Test
    void templateLifecycleWithRules() {
        JsonNode template = ensureTemplate("DATA_PROVIDER");
        String tid = template.path("id").asString();
        String docTemplate =
                template.path("documentTemplates").get(0).path("id").asString();
        assertThat(call("GET", "/v1/onboardingProcedureTemplates/" + tid, MANAGER, null)
                        .status())
                .isEqualTo(200);
        assertThat(call("GET", "/v1/onboardingProcedureTemplates/" + tid + "/identityAttributes", MANAGER, null)
                        .status())
                .isEqualTo(200);
        Answer attrs = call(
                "PUT",
                "/v1/onboardingProcedureTemplates/" + tid + "/identityAttributes",
                MANAGER,
                List.of(Map.of("code", "DATA_PROVIDER")));
        assertThat(attrs.status()).isIn(200, 204);

        Map<String, Object> presence = Map.of(
                "ruleType",
                "DOCUMENT_PRESENCE_CHECK",
                "name",
                "Statute present",
                "description",
                "The statute is uploaded",
                "validSince",
                "2024-01-01T00:00:00Z",
                "active",
                true,
                "forApproval",
                true,
                "required",
                true,
                "documentTemplate",
                Map.of("id", docTemplate));
        Answer rule = call("POST", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules", MANAGER, presence);
        assertThat(rule.status()).isEqualTo(201);
        String rid = rule.body().path("id").asString();

        Map<String, Object> composite = Map.of(
                "ruleType",
                "COMPOSITE",
                "name",
                "Both",
                "description",
                "and",
                "validSince",
                "2024-01-01T00:00:00Z",
                "active",
                true,
                "forApproval",
                false,
                "required",
                false,
                "strategy",
                "ALL",
                "rules",
                List.of(
                        Map.of(
                                "ruleType",
                                "DOCUMENT_PRESENCE_CHECK",
                                "name",
                                "a",
                                "description",
                                "",
                                "validSince",
                                "2024-01-01T00:00:00Z",
                                "documentTemplate",
                                Map.of("id", docTemplate)),
                        Map.of(
                                "ruleType",
                                "DOCUMENT_PRESENCE_CHECK",
                                "name",
                                "b",
                                "description",
                                "",
                                "validSince",
                                "2024-01-01T00:00:00Z",
                                "documentTemplate",
                                Map.of("id", docTemplate))));
        Answer comp = call("POST", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules", MANAGER, composite);
        assertThat(comp.status()).isIn(201, 400);

        Map<String, Object> contentCheck = Map.of(
                "ruleType",
                "DOCUMENT_CONTENT_CHECK",
                "name",
                "Remote",
                "description",
                "remote",
                "validSince",
                "2024-01-01T00:00:00Z",
                "active",
                true,
                "forApproval",
                false,
                "required",
                false,
                "documentTemplate",
                Map.of("id", docTemplate),
                "validationUri",
                "http://insecure.example/validate");
        assertThat(call("POST", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules", MANAGER, contentCheck)
                        .status())
                .isEqualTo(400);

        Answer list = call(
                "GET", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules?sort=name,ASC", MANAGER, null);
        assertThat(list.status()).isEqualTo(200);
        assertThat(call("GET", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules/" + rid, MANAGER, null)
                        .status())
                .isEqualTo(200);
        Map<String, Object> changed = new java.util.HashMap<>(presence);
        changed.put("name", "Renamed");
        assertThat(call("PUT", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules/" + rid, MANAGER, changed)
                        .status())
                .isEqualTo(200);

        String requestId =
                submittedRequest(APPLICANT, "DATA_PROVIDER").path("id").asString();
        assertThat(requestId).isNotBlank();

        assertThat(call("DELETE", "/v1/onboardingProcedureTemplates/" + tid + "/validationRules/" + rid, MANAGER, null)
                        .status())
                .isBetween(200, 409);
        Answer replace = call(
                "PUT",
                "/v1/onboardingProcedureTemplates/" + tid + "/validationRules",
                MANAGER,
                Map.of("content", List.of()));
        assertThat(replace.status()).isLessThan(500);
    }

    @Test
    void templateValidation() {
        Answer unknownType = call(
                "POST",
                "/v1/onboardingProcedureTemplates",
                MANAGER,
                Map.of(
                        "participantType",
                        Map.of("id", java.util.UUID.randomUUID().toString()),
                        "description",
                        "x",
                        "documentTemplates",
                        List.of(),
                        "expirationTimeframe",
                        1,
                        "expirationTimeframeTimeUnit",
                        "DAY"));
        assertThat(unknownType.status()).isEqualTo(400);
        Answer extra = call("POST", "/v1/onboardingProcedureTemplates", MANAGER, Map.of("bogus", true));
        assertThat(extra.status()).isEqualTo(400);
        assertThat(call("GET", "/v1/onboardingProcedureTemplates/" + java.util.UUID.randomUUID(), MANAGER, null)
                        .status())
                .isEqualTo(404);
    }
}
