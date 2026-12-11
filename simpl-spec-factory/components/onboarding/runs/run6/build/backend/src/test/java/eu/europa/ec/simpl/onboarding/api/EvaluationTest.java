package eu.europa.ec.simpl.onboarding.api;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static eu.europa.ec.simpl.onboarding.api.TemplateApiTest.child;
import static eu.europa.ec.simpl.onboarding.api.TemplateApiTest.content;
import static eu.europa.ec.simpl.onboarding.api.TemplateApiTest.eidasRule;
import static eu.europa.ec.simpl.onboarding.api.TemplateApiTest.presence;
import static eu.europa.ec.simpl.onboarding.api.TemplateApiTest.rule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import eu.europa.ec.simpl.onboarding.support.IntegrationTest;
import eu.europa.ec.simpl.onboarding.support.Tokens;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

class EvaluationTest extends IntegrationTest {

    private String rulesPath;
    private String uploadDoc;
    private String eidasDoc;

    @BeforeEach
    void template() throws Exception {
        JsonNode t = ensureTemplate(DATA_PROVIDER, doc("Statute", true, "UPLOAD"), doc("eIDAS", false, "EIDAS"));
        rulesPath = "/v1/onboardingProcedureTemplates/" + t.get("id").asString() + "/validationRules";
        uploadDoc = t.get("documentTemplates").get(0).get("id").asString();
        eidasDoc = t.get("documentTemplates").get(1).get("id").asString();
    }

    private void rules(Object... rules) throws Exception {
        callJson(HttpMethod.PUT, rulesPath, Tokens.manager(), Map.of("content", List.of(rules)), 200);
    }

    private String submitted(String app) throws Exception {
        JsonNode r = createRequest(app, DATA_PROVIDER, unique("Org"));
        String id = r.get("id").asString();
        upload(app, id, r.get("documents").get(0).get("id").asString(), PDF, 200);
        JsonNode s = callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null, 200);
        assertThat(s.get("status").get("value").asString()).isEqualTo("EVALUATING");
        return id;
    }

    private JsonNode settled(String id) {
        JsonNode[] out = new JsonNode[1];
        await().atMost(Duration.ofSeconds(20))
                .pollInterval(Duration.ofMillis(200))
                .until(() -> {
                    out[0] = get("/v1/onboardingRequests/" + id, Tokens.notary());
                    return !out[0].get("status").get("value").asString().equals("EVALUATING");
                });
        return out[0];
    }

    private static String execution(JsonNode request) {
        return request.get("documents")
                .get(0)
                .get("ruleExecutions")
                .get(0)
                .get("status")
                .asString();
    }

    @Test
    void allSuccessWithForApprovalApprovesAutomatically() throws Exception {
        var p = presence(uploadDoc);
        p.put("forApproval", true);
        rules(p, content(uploadDoc, validatorUri()));
        String id = submitted(Tokens.applicant(unique("auto")));
        JsonNode r = settled(id);
        assertThat(r.get("status").get("value").asString()).isEqualTo("APPROVED");
        assertThat(r.get("participantId")).isNotNull();
        WIREMOCK.verify(postRequestedFor(urlPathEqualTo("/validator/v1/validate"))
                .withHeader("Authorization", equalTo("Bearer svc-token")));
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> WIREMOCK.verify(postRequestedFor(urlPathEqualTo("/notify/"))
                        .withRequestBody(
                                com.github.tomakehurst.wiremock.client.WireMock.containing("Automatically Approved"))));
    }

    @Test
    void automaticApprovalFailureGoesToReview() throws Exception {
        var p = presence(uploadDoc);
        p.put("forApproval", true);
        rules(p);
        WIREMOCK.stubFor(post(urlPathEqualTo("/tier1/v2/participants"))
                .atPriority(1)
                .willReturn(aResponse().withStatus(500)));
        String id = submitted(Tokens.applicant(unique("autofail")));
        assertThat(settled(id).get("status").get("value").asString()).isEqualTo("IN_REVIEW");
    }

    @Test
    void requiredRejectedReturnsForCorrection() throws Exception {
        WIREMOCK.stubFor(post(urlPathEqualTo("/reject/v1/validate"))
                .willReturn(aResponse()
                        .withStatus(400)
                        .withHeader("Content-Type", "application/json")
                        .withBody(
                                "{\"errors\":[{\"code\":\"E1\",\"documentName\":\"x\",\"message\":\"Bad stamp\"}]}")));
        rules(content(uploadDoc, "http://localhost:" + WIREMOCK.port() + "/reject"));
        String app = Tokens.applicant(unique("rej"));
        String id = submitted(app);
        JsonNode r = settled(id);
        assertThat(r.get("status").get("value").asString()).isEqualTo("IN_PROGRESS");
        JsonNode exec = r.get("documents").get(0).get("ruleExecutions").get(0);
        assertThat(exec.get("status").asString()).isEqualTo("REJECTED");
        assertThat(exec.get("remarks").get(0).get("message").asString()).isEqualTo("Bad stamp");
        // unchanged content: the REJECTED execution is not run again, the request goes to review (D8 as settled)
        JsonNode again = callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null, 200);
        assertThat(again.get("status").get("value").asString()).isEqualTo("IN_REVIEW");
    }

    @Test
    void faultsGoToReviewAndCanBeRetried() throws Exception {
        WIREMOCK.stubFor(post(urlPathEqualTo("/fault/v1/validate"))
                .willReturn(aResponse().withStatus(200)));
        rules(content(uploadDoc, "http://localhost:" + WIREMOCK.port() + "/fault"));
        String id = submitted(Tokens.applicant(unique("fault")));
        JsonNode r = settled(id);
        assertThat(r.get("status").get("value").asString()).isEqualTo("IN_REVIEW");
        assertThat(execution(r)).isEqualTo("FAULT");
        WIREMOCK.stubFor(post(urlPathEqualTo("/fault/v1/validate"))
                .atPriority(1)
                .willReturn(aResponse().withStatus(204)));
        call(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/evaluateFaultRules", Tokens.notary(), null, 204);
        JsonNode retried = settled(id);
        assertThat(execution(retried)).isEqualTo("SUCCESS");
        assertThat(retried.get("status").get("value").asString()).isEqualTo("IN_REVIEW");
        JsonNode none = callJson(
                HttpMethod.POST, "/v1/onboardingRequests/" + id + "/evaluateFaultRules", Tokens.notary(), null, 400);
        assertThat(none.get("detail").asString()).isEqualTo("Validation rule executions in FAULT status not found");
    }

    @Test
    void validatorUnreachableOrWithoutAnswerIsFault() throws Exception {
        rules(content(uploadDoc, "http://127.0.0.1:1/none"));
        assertThat(execution(settled(submitted(Tokens.applicant(unique("down"))))))
                .isEqualTo("FAULT");
        WIREMOCK.stubFor(post(urlPathEqualTo("/tokenless/v1/validate"))
                .willReturn(aResponse().withStatus(400)));
        rules(content(uploadDoc, "http://localhost:" + WIREMOCK.port() + "/tokenless"));
        assertThat(execution(settled(submitted(Tokens.applicant(unique("empty400"))))))
                .isEqualTo("FAULT");
        WIREMOCK.stubFor(post(urlPathEqualTo("/broken/v1/validate"))
                .willReturn(aResponse().withStatus(500)));
        rules(content(uploadDoc, "http://localhost:" + WIREMOCK.port() + "/broken"));
        assertThat(execution(settled(submitted(Tokens.applicant(unique("err500"))))))
                .isEqualTo("FAULT");
    }

    @Test
    void compositeAndEidasRules() throws Exception {
        var all = rule("COMPOSITE", "All");
        all.put("strategy", "ALL");
        all.put("rules", List.of(child(presence(uploadDoc)), child(eidasRule(eidasDoc, "CONTAINS", "IT"))));
        var any = rule("COMPOSITE", "Any");
        any.put("strategy", "AT_LEAST_ONE");
        any.put("required", false);
        any.put("rules", List.of(child(eidasRule(eidasDoc, "IS_PRESENT", null)), child(presence(uploadDoc))));
        var eid = eidasRule(eidasDoc, "IS_PRESENT", null);
        eid.put("required", false);
        rules(all, any, eid);

        // without a fetched eIDAS document the eIDAS checks are REJECTED, ALL is REJECTED and required
        String app = Tokens.applicant(unique("noeid"));
        JsonNode r = settled(submitted(app));
        assertThat(r.get("status").get("value").asString()).isEqualTo("IN_PROGRESS");

        String user = unique("eid");
        String eidas = Tokens.eidasApplicant(user);
        JsonNode created = createRequest(eidas, DATA_PROVIDER, unique("Org"));
        String id = created.get("id").asString();
        upload(eidas, id, created.get("documents").get(0).get("id").asString(), PDF, 200);
        call(
                HttpMethod.POST,
                "/v1/onboardingRequests/" + id + "/documents/"
                        + created.get("documents").get(1).get("id").asString() + "/eidasAttributes",
                eidas,
                null,
                204);
        callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", eidas, null, 200);
        JsonNode ok = settled(id);
        assertThat(ok.get("status").get("value").asString()).isEqualTo("IN_REVIEW");
        JsonNode execs = ok.get("documents").get(1).get("ruleExecutions");
        assertThat(execs).hasSize(3);
        for (JsonNode e : execs) {
            assertThat(e.get("status").asString()).isEqualTo("SUCCESS");
        }
        rules();
    }

    @Test
    void submitWithoutRulesGoesStraightToReview() throws Exception {
        rules();
        String app = Tokens.applicant(unique("norules"));
        JsonNode r = createRequest(app, DATA_PROVIDER, unique("Org"));
        String id = r.get("id").asString();
        upload(app, id, r.get("documents").get(0).get("id").asString(), PDF, 200);
        JsonNode s = callJson(HttpMethod.POST, "/v1/onboardingRequests/" + id + "/submit", app, null, 200);
        assertThat(s.get("status").get("value").asString()).isEqualTo("IN_REVIEW");
    }
}
