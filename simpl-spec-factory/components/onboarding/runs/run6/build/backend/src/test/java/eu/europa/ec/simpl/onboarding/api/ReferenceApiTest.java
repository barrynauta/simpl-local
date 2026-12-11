package eu.europa.ec.simpl.onboarding.api;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.onboarding.support.IntegrationTest;
import eu.europa.ec.simpl.onboarding.support.Tokens;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

class ReferenceApiTest extends IntegrationTest {

    @Test
    void participantTypesAndStatuses() throws Exception {
        assertThat(get("/v1/participantTypes", null)).hasSize(4);
        JsonNode statuses = get("/v1/onboardingStatus", Tokens.notary());
        assertThat(statuses).hasSize(5);
        assertThat(statuses.get(0).get("label").asString()).isEqualTo("IN PROGRESS");
        String id = statuses.get(4).get("id").asString();
        call(HttpMethod.PATCH, "/v1/onboardingStatus/" + id + "?label=Rejected!", Tokens.manager(), null, 204);
        assertThat(get("/v1/onboardingStatus", Tokens.notary())
                        .get(4)
                        .get("label")
                        .asString())
                .isEqualTo("Rejected!");
        call(HttpMethod.PATCH, "/v1/onboardingStatus/" + id + "?label=REJECTED", Tokens.manager(), null, 204);
        call(
                HttpMethod.PATCH,
                "/v1/onboardingStatus/00000000-0000-0000-0000-000000000000?label=x",
                Tokens.manager(),
                null,
                404);
        call(HttpMethod.PATCH, "/v1/onboardingStatus/" + id, Tokens.manager(), null, 400);
        call(HttpMethod.PATCH, "/v1/onboardingStatus/" + id + "?label=", Tokens.manager(), null, 400);
    }

    @Test
    void mimeTypes() throws Exception {
        JsonNode page = get("/v1/mimeTypes?size=2&sort=value,desc", Tokens.manager());
        assertThat(page.get("content")).hasSize(2);
        assertThat(page.get("page").get("totalElements").asLong()).isGreaterThanOrEqualTo(3);
        JsonNode bad = callJson(
                HttpMethod.POST,
                "/v1/mimeTypes",
                Tokens.manager(),
                Map.of("value", "application/x-not-a-thing", "description", "x"),
                422);
        assertThat(bad.get("type").asString()).isEqualTo("urn:problem-type:simpl:mimeTypeNotSupported");
        callJson(
                HttpMethod.POST,
                "/v1/mimeTypes",
                Tokens.manager(),
                Map.of("value", "application/pdf", "description", "dup"),
                409);
        callJson(HttpMethod.POST, "/v1/mimeTypes", Tokens.manager(), Map.of("value", "text/csv"), 400);
        String value = "application/vnd.ms-excel";
        JsonNode created = callJson(
                HttpMethod.POST,
                "/v1/mimeTypes",
                Tokens.manager(),
                Map.of("value", value, "description", "Excel"),
                201);
        String id = created.get("id").asString();
        assertThat(get("/v1/mimeTypes/" + id, Tokens.notary()).get("value").asString())
                .isEqualTo(value);
        assertThat(callJson(
                                HttpMethod.PUT,
                                "/v1/mimeTypes/" + id,
                                Tokens.manager(),
                                Map.of("value", value, "description", "Spreadsheet"),
                                200)
                        .get("description")
                        .asString())
                .isEqualTo("Spreadsheet");
        callJson(HttpMethod.PUT, "/v1/mimeTypes/" + id, Tokens.manager(), Map.of("value", "application/pdf"), 409);
        callJson(HttpMethod.PUT, "/v1/mimeTypes/" + id, Tokens.manager(), Map.of("value", "nonsense/zzz"), 422);
        callJson(HttpMethod.PUT, "/v1/mimeTypes/" + id, Tokens.manager(), Map.of("value", "text/csv"), 200);
        callJson(HttpMethod.PUT, "/v1/mimeTypes/" + id, Tokens.manager(), Map.of(), 400);
        // CORRECTIONS.md: PUT replaces, so a body without value is refused
        callJson(HttpMethod.PUT, "/v1/mimeTypes/" + id, Tokens.manager(), Map.of("description", "Only"), 400);
        callJson(
                HttpMethod.PUT,
                "/v1/mimeTypes/00000000-0000-0000-0000-000000000000",
                Tokens.manager(),
                Map.of("value", "text/csv", "description", "x"),
                404);
        call(HttpMethod.DELETE, "/v1/mimeTypes/" + id, Tokens.manager(), null, 204);
        callJson(HttpMethod.GET, "/v1/mimeTypes/" + id, Tokens.manager(), null, 404);
        callJson(HttpMethod.DELETE, "/v1/mimeTypes/" + id, Tokens.manager(), null, 404);
        ensureTemplate(CONSUMER, doc("Statute", true, "UPLOAD"));
        callJson(HttpMethod.DELETE, "/v1/mimeTypes/" + PDF_MIME, Tokens.manager(), null, 409);
        assertThat(get("/v1/mimeTypes/supported?search=PDF", Tokens.manager()).toString())
                .contains("application/pdf");
        assertThat(get("/v1/mimeTypes/supported", Tokens.manager()).size()).isGreaterThan(100);
    }

    @Test
    void eidasCatalogue() throws Exception {
        JsonNode all = get("/v1/eidasAttributes", Tokens.manager());
        assertThat(all.size()).isGreaterThan(20);
        assertThat(all.get(0).get("friendlyName").asString()).isEqualTo("PersonIdentifier");
    }
}
