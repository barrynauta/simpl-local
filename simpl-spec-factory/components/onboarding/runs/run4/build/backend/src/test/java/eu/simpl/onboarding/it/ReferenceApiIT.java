package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import tools.jackson.databind.JsonNode;

class ReferenceApiIT extends IntegrationTestBase {

    @Test
    void participantTypesArePublicAndSeeded() throws Exception {
        Answer a = get("/v1/participantTypes", null);
        assertThat(a.status()).isEqualTo(200);
        assertThat(a.body()).hasSize(4);
        assertThat(a.body().toString()).contains("CONSUMER", "DATA_PROVIDER", "INFRASTRUCTURE_PROVIDER",
                "APPLICATION_PROVIDER");
    }

    @Test
    void statusesAndLabels() throws Exception {
        Answer a = get("/v1/onboardingStatus", NOTARY);
        assertThat(a.status()).isEqualTo(200);
        assertThat(a.body()).hasSize(5);
        JsonNode inReview = null;
        for (JsonNode s : a.body()) {
            if (s.get("value").asString().equals("IN_REVIEW")) {
                inReview = s;
            }
        }
        assertThat(inReview).isNotNull();
        assertThat(inReview.get("label").asString()).isEqualTo("IN REVIEW");
        String id = inReview.get("id").asString();
        assertThat(patch("/v1/onboardingStatus/" + id + "?label=Reviewing", MANAGER, null).status()).isEqualTo(204);
        assertThat(get("/v1/onboardingStatus", NOTARY).body().toString()).contains("Reviewing");
        assertThat(patch("/v1/onboardingStatus/" + id + "?label=IN REVIEW", MANAGER, null).status()).isEqualTo(204);
        assertThat(get("/v1/onboardingStatus", NOTARY).body().toString()).contains("IN REVIEW");
        Answer huge = get("/v1/mimeTypes?page=325401371", MANAGER);
        assertThat(huge.status()).isEqualTo(200);
        assertThat(huge.body().get("content")).isEmpty();
        assertThat(put("/v1/mimeTypes/supported", MANAGER, "{}").status()).isEqualTo(405);
        assertThat(delete("/v1/mimeTypes/supported", MANAGER).status()).isEqualTo(405);
        assertThat(get("/v1/onboardingRequests?page=325401371&size=100", NOTARY).status()).isEqualTo(200);
        assertThat(patch("/v1/onboardingStatus/" + UUID.randomUUID() + "?label=x", MANAGER, null).status())
                .isEqualTo(404);
        assertThat(patch("/v1/onboardingStatus/" + id, MANAGER, null).status()).isEqualTo(400);
    }

    @Test
    void mimeTypesLifecycle() throws Exception {
        Answer created = post("/v1/mimeTypes", MANAGER, "{\"value\":\"image/png\",\"description\":\"PNG\"}");
        if (created.status() == 409) {
            created = null;
        } else {
            assertThat(created.status()).isEqualTo(201);
        }
        String id = mimeType("image/png");
        Answer dup = post("/v1/mimeTypes", MANAGER, "{\"value\":\"image/png\",\"description\":\"again\"}");
        assertThat(dup.status()).isEqualTo(409);
        assertThat(dup.type()).isEqualTo("urn:problem-type:simpl:conflict");
        assertThat(dup.contentType()).startsWith("application/problem+json");
        Answer unsupported = post("/v1/mimeTypes", MANAGER, "{\"value\":\"foo/bar-baz\",\"description\":\"x\"}");
        assertThat(unsupported.status()).isEqualTo(422);
        assertThat(unsupported.type()).isEqualTo("urn:problem-type:simpl:unprocessableEntity");
        assertThat(post("/v1/mimeTypes", MANAGER, "{\"description\":\"x\"}").status()).isEqualTo(400);
        assertThat(post("/v1/mimeTypes", MANAGER, "{\"value\":").status()).isEqualTo(400);
        assertThat(post("/v1/mimeTypes", MANAGER, null).status()).isIn(400, 415);

        Answer one = get("/v1/mimeTypes/" + id, MANAGER);
        assertThat(one.status()).isEqualTo(200);
        assertThat(one.text("value")).isEqualTo("image/png");
        assertThat(get("/v1/mimeTypes/" + UUID.randomUUID(), MANAGER).status()).isEqualTo(404);
        assertThat(get("/v1/mimeTypes/not-a-uuid", MANAGER).status()).isEqualTo(400);

        Answer upd = put("/v1/mimeTypes/" + id, MANAGER, "{\"value\":\"image/png\",\"description\":\"Portable\"}");
        assertThat(upd.status()).isEqualTo(200);
        assertThat(upd.text("description")).isEqualTo("Portable");
        assertThat(put("/v1/mimeTypes/" + id, MANAGER, "{\"value\":\"nope/nope-nope\"}").status()).isEqualTo(400);
        assertThat(put("/v1/mimeTypes/" + id, MANAGER, "{}").status()).isEqualTo(400);

        Answer page = get("/v1/mimeTypes?page=0&size=1&sort=value,DESC", MANAGER);
        assertThat(page.status()).isEqualTo(200);
        assertThat(page.body().get("content")).hasSize(1);
        assertThat(page.body().get("page").get("size").asInt()).isEqualTo(1);
        assertThat(get("/v1/mimeTypes?sort=nope", MANAGER).status()).isEqualTo(400);
        assertThat(get("/v1/mimeTypes?size=0", MANAGER).status()).isEqualTo(400);
        assertThat(get("/v1/mimeTypes?page=999", MANAGER).body().get("content")).isEmpty();

        Answer supported = get("/v1/mimeTypes/supported?search=png", MANAGER);
        assertThat(supported.body().toString()).contains("image/png");

        assertThat(delete("/v1/mimeTypes/" + id, MANAGER).status()).isEqualTo(204);
        assertThat(delete("/v1/mimeTypes/" + id, MANAGER).status()).isEqualTo(404);
    }

    @Test
    void eidasAttributesAndVersion() throws Exception {
        Answer a = get("/v1/eidasAttributes", MANAGER);
        assertThat(a.status()).isEqualTo(200);
        assertThat(a.body().toString()).contains("LegalName", "NATURAL_PERSON");
        Answer v = get("/v1/info/version", null);
        assertThat(v.status()).isEqualTo(200);
        assertThat(v.body().get("build").get("artifact").asString()).isEqualTo("onboarding-be");
    }

    @Test
    void errorsFollowTheContract() throws Exception {
        Answer noToken = get("/v1/onboardingRequests", null);
        assertThat(noToken.status()).isEqualTo(401);
        assertThat(noToken.type()).isEqualTo("urn:problem-type:simpl:unauthorized");
        Answer method = call(HttpMethod.DELETE, "/v1/participantTypes", MANAGER, null);
        assertThat(method.status()).isEqualTo(405);
        assertThat(method.type()).isNull();
        Answer unknown = get("/v1/nothing-here", MANAGER);
        assertThat(unknown.status()).isEqualTo(404);
        mvc.perform(MockMvcRequestBuilders.get("/v1/participantTypes").header("traceparent",
                        "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        mvc.perform(options("/v1/participantTypes").header("Origin", "http://localhost:4633")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4633"));
    }

    @Test
    void openApiAndHealthAreServed() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get("/v1/openapi/onboarding-v1.yaml")).andExpect(MockMvcResultMatchers.status().isOk());
        mvc.perform(MockMvcRequestBuilders.get("/v1/openapi/onboarding-tier1-v2.yaml")).andExpect(MockMvcResultMatchers.status().isOk());
        mvc.perform(MockMvcRequestBuilders.get("/actuator/health/readiness")).andExpect(MockMvcResultMatchers.status().isOk());
        mvc.perform(MockMvcRequestBuilders.get("/actuator/health/liveness")).andExpect(MockMvcResultMatchers.status().isOk());
    }
}
