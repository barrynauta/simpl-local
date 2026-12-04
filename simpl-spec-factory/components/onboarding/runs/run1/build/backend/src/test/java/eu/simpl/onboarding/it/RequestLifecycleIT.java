package eu.simpl.onboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.onboarding.domain.CredentialIdPolicy;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

/** The request lifecycle of decisions D7 to D18 through the API. */
class RequestLifecycleIT extends IntegrationTestBase {

    private static User applicant() {
        return new User(
                UUID.randomUUID().toString(),
                "app" + UUID.randomUUID().toString().substring(0, 6),
                List.of("APPLICANT"),
                null);
    }

    @Test
    void createUploadSubmitApproveAndCredential() throws Exception {
        template("CONSUMER", List.of(Map.of("code", "CONSUMER")));
        User a = applicant();
        JsonNode r = createRequest(a, "Acme " + UUID.randomUUID(), "CONSUMER");
        String id = r.get("id").asString();
        assertThat(status(r)).isEqualTo("IN_PROGRESS");
        assertThat(r.get("status").get("label").asString()).isEqualTo("In progress");
        assertThat(r.get("applicant").get("username").asString()).isEqualTo(a.username());
        assertThat(r.get("applicant").has("password")).isFalse();
        assertThat(r.get("onboardingTemplate").get("applicationInstructions").asString())
                .isEqualTo("Upload the statutes");
        assertThat(r.get("expirationTimeframe").asInt()).isEqualTo(1000);
        assertThat(r.get("identityAttributes").get(0).get("code").asString()).isEqualTo("CONSUMER");

        Answer submitEmpty = post_(a, "/v1/onboardingRequests/" + id + "/submit", null);
        assertThat(submitEmpty.status()).isEqualTo(400);
        assertThat(submitEmpty.type()).isEqualTo(problem("preconditionNotMet"));
        assertThat(submitEmpty.text("detail")).containsIgnoringCase("Missing mandatory documents");

        String doc = documentId(r, "Statutes");
        assertThat(upload(a, id, doc, PDF).status()).isEqualTo(200);
        Answer got = get_(a, "/v1/onboardingRequests/" + id + "/documents/" + doc);
        assertThat(got.status()).isEqualTo(200);
        assertThat(got.body().get("hasContent").asBoolean()).isTrue();
        assertThat(got.body().get("filename").asString()).isEqualTo("file.pdf");

        assertThat(post_(a, "/v1/onboardingRequests/" + id + "/comments", Map.of("content", "Hello\nnotary"))
                        .status())
                .isEqualTo(200);

        Answer submitted = post_(a, "/v1/onboardingRequests/" + id + "/submit", null);
        assertThat(submitted.status()).isEqualTo(200);
        assertThat(status(submitted.body())).isEqualTo("IN_REVIEW");

        // review window: applicant cannot change, notary can comment and set attributes
        assertThat(upload(a, id, doc, PDF).type()).isEqualTo(problem("invalidState"));
        Answer c = post_(a, "/v1/onboardingRequests/" + id + "/comments", Map.of("content", "late"));
        assertThat(c.status()).isEqualTo(409);
        assertThat(c.text("detail")).contains("Operation not permitted");
        assertThat(post_(NOTARY, "/v1/onboardingRequests/" + id + "/comments", Map.of("content", "ok"))
                        .status())
                .isEqualTo(200);
        assertThat(call(
                                NOTARY,
                                HttpMethod.PUT,
                                "/v1/onboardingRequests/" + id + "/identityAttributes",
                                List.of(Map.of("code", "DATA_SEARCHER"), Map.of("code", "CONSUMER")))
                        .status())
                .isEqualTo(204);
        assertThat(get_(NOTARY, "/v1/onboardingRequests/" + id + "/identityAttributes")
                        .body()
                        .size())
                .isEqualTo(2);

        Answer approved = post_(NOTARY, "/v1/onboardingRequests/" + id + "/approve", null);
        assertThat(approved.status()).isEqualTo(200);
        assertThat(status(approved.body())).isEqualTo("APPROVED");
        assertThat(approved.body().get("participantId")).isNotNull();
        STUBS.verify(postRequestedFor(urlPathEqualTo("/idp/participants")));

        Answer again = post_(NOTARY, "/v1/onboardingRequests/" + id + "/approve", null);
        assertThat(again.status()).isEqualTo(409);
        assertThat(post_(NOTARY, "/v1/onboardingRequests/" + id + "/reject", Map.of("rejectionCause", "x"))
                        .status())
                .isEqualTo(409);

        assertThat(call(a, HttpMethod.PATCH, "/v1/onboardingRequests/" + id, Map.of("credentialId", "abc"))
                        .status())
                .isEqualTo(400);
        String credential = CredentialIdPolicy.encode(new byte[48]);
        Answer patched = call(a, HttpMethod.PATCH, "/v1/onboardingRequests/" + id, Map.of("credentialId", credential));
        assertThat(patched.status()).isEqualTo(200);
        assertThat(patched.body().get("credentialId").asString()).isEqualTo(credential);

        assertThat(call(a, HttpMethod.DELETE, "/v1/onboardingRequests/" + id, null)
                        .status())
                .isEqualTo(409);
        assertThat(call(NOTARY, HttpMethod.DELETE, "/v1/onboardingRequests/" + id, null)
                        .status())
                .isEqualTo(204);
        assertThat(get_(NOTARY, "/v1/onboardingRequests/" + id).status()).isEqualTo(404);
        assertThat(sentMail).isNotEmpty();
    }

    @Test
    void revisionRejectAndOwnership() throws Exception {
        template("CONSUMER", List.of());
        User a = applicant();
        JsonNode r = createRequest(a, "Beta " + UUID.randomUUID(), "CONSUMER");
        String id = r.get("id").asString();
        String doc = documentId(r, "Statutes");

        // not the owner: 404 everywhere, same as unknown
        assertThat(get_(APPLICANT2, "/v1/onboardingRequests/" + id).type()).isEqualTo(problem("resourceNotFound"));
        assertThat(upload(APPLICANT2, id, doc, PDF).status()).isEqualTo(404);

        // notary actions outside IN_REVIEW
        assertThat(post_(NOTARY, "/v1/onboardingRequests/" + id + "/approve", null)
                        .type())
                .isEqualTo(problem("invalidState"));
        assertThat(post_(NOTARY, "/v1/onboardingRequests/" + id + "/requestRevision", null)
                        .status())
                .isEqualTo(409);
        assertThat(post_(
                                NOTARY,
                                "/v1/onboardingRequests/" + id + "/documents",
                                Map.of("description", "More", "mimeType", Map.of("id", mimeTypeId("application/pdf"))))
                        .status())
                .isEqualTo(409);

        // applicant cannot set the timeframe; notary can, within 1 to 1000
        assertThat(call(a, HttpMethod.PATCH, "/v1/onboardingRequests/" + id, Map.of("expirationTimeframe", 5))
                        .status())
                .isEqualTo(400);
        assertThat(call(
                                NOTARY,
                                HttpMethod.PATCH,
                                "/v1/onboardingRequests/" + id,
                                Map.of("expirationTimeframe", 1001, "expirationTimeframeTimeUnit", "DAY"))
                        .status())
                .isEqualTo(400);
        Answer tf = call(
                NOTARY,
                HttpMethod.PATCH,
                "/v1/onboardingRequests/" + id,
                Map.of("expirationTimeframe", 900, "expirationTimeframeTimeUnit", "DAY"));
        assertThat(tf.status()).isEqualTo(200);
        assertThat(tf.body().get("expirationTimeframeTimeUnit").asString()).isEqualTo("DAY");
        assertThat(call(NOTARY, HttpMethod.PATCH, "/v1/onboardingRequests/" + id, Map.of("credentialId", "x"))
                        .status())
                .isIn(400, 409);

        upload(a, id, doc, PDF);
        assertThat(call(a, HttpMethod.DELETE, "/v1/onboardingRequests/" + id + "/documents/" + doc, null)
                        .status())
                .isEqualTo(204);
        assertThat(call(a, HttpMethod.DELETE, "/v1/onboardingRequests/" + id + "/documents/" + UUID.randomUUID(), null)
                        .status())
                .isEqualTo(404);
        upload(a, id, doc, PDF);
        assertThat(status(post_(a, "/v1/onboardingRequests/" + id + "/submit", null)
                        .body()))
                .isEqualTo("IN_REVIEW");

        Answer added = post_(
                NOTARY,
                "/v1/onboardingRequests/" + id + "/documents",
                Map.of("description", "Bank letter", "mimeType", Map.of("id", mimeTypeId("application/pdf"))));
        assertThat(added.status()).isEqualTo(200);
        assertThat(post_(
                                NOTARY,
                                "/v1/onboardingRequests/" + id + "/documents",
                                Map.of(
                                        "description",
                                        "x",
                                        "mimeType",
                                        Map.of("id", UUID.randomUUID().toString())))
                        .type())
                .isEqualTo(problem("invalidInput"));
        assertThat(post_(NOTARY, "/v1/onboardingRequests/" + id + "/evaluateFaultRules", null)
                        .type())
                .isEqualTo(problem("preconditionNotMet"));
        Answer approveNoAttr = post_(NOTARY, "/v1/onboardingRequests/" + id + "/approve", null);
        assertThat(approveNoAttr.type()).isEqualTo(problem("preconditionNotMet"));

        Answer revision = post_(NOTARY, "/v1/onboardingRequests/" + id + "/requestRevision", null);
        assertThat(status(revision.body())).isEqualTo("IN_PROGRESS");
        // the requested slot is mandatory and empty: submit refused
        assertThat(post_(a, "/v1/onboardingRequests/" + id + "/submit", null).type())
                .isEqualTo(problem("preconditionNotMet"));
        JsonNode current = get_(a, "/v1/onboardingRequests/" + id).body();
        for (JsonNode d : current.get("documents")) {
            if (!d.get("hasContent").asBoolean()
                    && !"EIDAS".equals(d.get("type").asString())) {
                assertThat(upload(a, id, d.get("id").asString(), PDF).status()).isEqualTo(200);
            }
        }
        assertThat(status(post_(a, "/v1/onboardingRequests/" + id + "/submit", null)
                        .body()))
                .isEqualTo("IN_REVIEW");

        assertThat(post_(NOTARY, "/v1/onboardingRequests/" + id + "/reject", Map.of())
                        .status())
                .isEqualTo(400);
        assertThat(post_(NOTARY, "/v1/onboardingRequests/" + id + "/reject", Map.of("rejectionCause", "x".repeat(256)))
                        .status())
                .isEqualTo(400);
        Answer rejected =
                post_(NOTARY, "/v1/onboardingRequests/" + id + "/reject", Map.of("rejectionCause", "Incomplete"));
        assertThat(status(rejected.body())).isEqualTo("REJECTED");
        assertThat(rejected.body().get("rejectionCause").asString()).isEqualTo("Incomplete");
    }

    @Test
    void creationRulesAndLimits() throws Exception {
        template("CONSUMER", List.of());
        User a = applicant();
        String org = "Gamma " + UUID.randomUUID();
        createRequest(a, org, "CONSUMER");
        Answer dup = post_(
                a,
                "/tier1/v2/onboardingRequests",
                Map.of(
                        "organization",
                        "  " + org.toUpperCase() + " ",
                        "contactEmail",
                        "c@example.org",
                        "participantType",
                        Map.of("value", "CONSUMER")));
        assertThat(dup.type()).isEqualTo(problem("duplicateResource"));
        assertThat(dup.text("detail")).contains("same organisation name");

        assertThat(post_(
                                NOTARY,
                                "/tier1/v2/onboardingRequests",
                                Map.of(
                                        "organization",
                                        "n",
                                        "contactEmail",
                                        "c@example.org",
                                        "participantType",
                                        Map.of("value", "CONSUMER")))
                        .status())
                .isEqualTo(403);
        assertThat(post_(
                                a,
                                "/tier1/v2/onboardingRequests",
                                Map.of(
                                        "organization",
                                        "x",
                                        "contactEmail",
                                        "not-an-email",
                                        "participantType",
                                        Map.of("value", "CONSUMER")))
                        .status())
                .isEqualTo(400);
        assertThat(post_(
                                a,
                                "/tier1/v2/onboardingRequests",
                                Map.of(
                                        "organization",
                                        "x",
                                        "contactEmail",
                                        "c@example.org",
                                        "participantType",
                                        Map.of("value", "PRODUCER")))
                        .status())
                .isEqualTo(400);
        clearTemplate("INFRASTRUCTURE_PROVIDER");
        assertThat(post_(
                                a,
                                "/tier1/v2/onboardingRequests",
                                Map.of(
                                        "organization",
                                        "x",
                                        "contactEmail",
                                        "c@example.org",
                                        "participantType",
                                        Map.of("value", "INFRASTRUCTURE_PROVIDER")))
                        .status())
                .isEqualTo(400);

        // a caller without role gets the APPLICANT role assigned
        User fresh = newUser("fresh");
        createRequest(fresh, "Fresh " + UUID.randomUUID(), "CONSUMER");
        STUBS.verify(
                postRequestedFor(urlPathMatching("/admin/realms/simpl/users/" + fresh.sub() + "/role-mappings/realm")));

        // role assignment fails: request removed again, 503
        STUBS.stubFor(post(urlPathMatching("/admin/realms/simpl/users/.*/role-mappings/realm"))
                .atPriority(1)
                .willReturn(aResponse().withStatus(500)));
        User fresh2 = newUser("fresh2");
        Answer failed = post_(
                fresh2,
                "/tier1/v2/onboardingRequests",
                Map.of(
                        "organization",
                        "F2",
                        "contactEmail",
                        "c@example.org",
                        "participantType",
                        Map.of("value", "CONSUMER")));
        assertThat(failed.status()).isEqualTo(503);
        assertThat(failed.type()).isEqualTo(problem("dependencyUnavailable"));

        // pending role request: 403
        STUBS.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathEqualTo("/usersroles/roleRequests"))
                .atPriority(1)
                .willReturn(com.github.tomakehurst.wiremock.client.WireMock.okJson("[{\"status\":\"PENDING\"}]")));
        Answer pending = post_(
                applicant(),
                "/tier1/v2/onboardingRequests",
                Map.of(
                        "organization",
                        "P",
                        "contactEmail",
                        "c@example.org",
                        "participantType",
                        Map.of("value", "CONSUMER")));
        assertThat(pending.status()).isEqualTo(403);
    }

    @Test
    void searchFiltersAndPaging() throws Exception {
        template("CONSUMER", List.of());
        User a = applicant();
        String tag = UUID.randomUUID().toString().substring(0, 8);
        createRequest(a, "Search " + tag + " one", "CONSUMER");
        createRequest(a, "Search " + tag + " two", "CONSUMER");
        Answer own = get_(a, "/v1/onboardingRequests?page=0&size=1");
        assertThat(own.status()).isEqualTo(200);
        assertThat(own.body().get("page").get("totalElements").asLong()).isEqualTo(2);
        assertThat(own.body().get("content").size()).isEqualTo(1);
        Answer filtered = get_(
                NOTARY,
                "/v1/onboardingRequests?organization=" + tag.toUpperCase()
                        + "&status=IN_PROGRESS&email=" + a.username().toUpperCase()
                        + "&creationTimestampFrom=2020-01-01T00:00:00Z&lastStatusUpdateTimestampTo=2100-01-01T00:00:00Z"
                        + "&sort=organization,asc");
        assertThat(filtered.status()).isEqualTo(200);
        assertThat(filtered.body().get("page").get("totalElements").asLong()).isEqualTo(2);
        assertThat(get_(NOTARY, "/v1/onboardingRequests?status=NEW").status()).isEqualTo(400);
        assertThat(get_(NOTARY, "/v1/onboardingRequests?size=101").status()).isEqualTo(400);
        assertThat(get_(NOTARY, "/v1/onboardingRequests?page=-1").status()).isEqualTo(400);
        assertThat(get_(NOTARY, "/v1/onboardingRequests?creationTimestampFrom=yesterday")
                        .status())
                .isEqualTo(400);
        assertThat(get_(OTHER, "/v1/onboardingRequests").type()).isEqualTo(problem("accessDenied"));
        assertThat(get_(null, "/v1/onboardingRequests").type()).isEqualTo(problem("authenticationRequired"));
    }

    @Test
    void approvalCompensatesWhenAttributeAssignmentFails() throws Exception {
        template("CONSUMER", List.of(Map.of("code", "CONSUMER")));
        User a = applicant();
        JsonNode r = createRequest(a, "Delta " + UUID.randomUUID(), "CONSUMER");
        String id = r.get("id").asString();
        upload(a, id, documentId(r, "Statutes"), PDF);
        post_(a, "/v1/onboardingRequests/" + id + "/submit", null);
        STUBS.stubFor(put(urlPathMatching("/sap/participants/.*/identityAttributes"))
                .atPriority(1)
                .willReturn(aResponse().withStatus(503)));
        Answer failed = post_(NOTARY, "/v1/onboardingRequests/" + id + "/approve", null);
        assertThat(failed.status()).isEqualTo(503);
        STUBS.verify(deleteRequestedFor(urlPathMatching("/idp/participants/.*")));
        assertThat(status(get_(NOTARY, "/v1/onboardingRequests/" + id).body())).isEqualTo("IN_REVIEW");

        STUBS.stubFor(post(urlPathEqualTo("/idp/participants"))
                .atPriority(1)
                .willReturn(aResponse().withFixedDelay(6000).withStatus(201)));
        Answer timeout = post_(NOTARY, "/v1/onboardingRequests/" + id + "/approve", null);
        assertThat(timeout.status()).isIn(503, 504);
    }

    @Test
    void eidasDocumentFetch() throws Exception {
        template("DATA_PROVIDER", List.of());
        User e = eidasUser("eid" + UUID.randomUUID().toString().substring(0, 5));
        JsonNode r = createRequest(e, "Eidas " + UUID.randomUUID(), "DATA_PROVIDER");
        String id = r.get("id").asString();
        String eid = documentId(r, "eID");
        String statutes = documentId(r, "Statutes");
        assertThat(post_(e, "/v1/onboardingRequests/" + id + "/documents/" + statutes + "/eidasAttributes", null)
                        .type())
                .isEqualTo(problem("preconditionNotMet"));
        assertThat(post_(e, "/v1/onboardingRequests/" + id + "/documents/" + eid + "/eidasAttributes", null)
                        .status())
                .isEqualTo(204);
        Answer attrs = get_(e, "/v1/onboardingRequests/" + id + "/documents/" + eid + "/eidasAttributes");
        assertThat(attrs.status()).isEqualTo(200);
        assertThat(attrs.body().toString()).contains("Tester");
        assertThat(get_(NOTARY, "/v1/onboardingRequests/" + id + "/documents/" + eid + "/eidasAttributes")
                        .status())
                .isEqualTo(200);

        User plain = applicant();
        JsonNode r2 = createRequest(plain, "Plain " + UUID.randomUUID(), "DATA_PROVIDER");
        Answer refused = post_(
                plain,
                "/v1/onboardingRequests/" + r2.get("id").asString() + "/documents/" + documentId(r2, "eID")
                        + "/eidasAttributes",
                null);
        assertThat(refused.type()).isEqualTo(problem("authenticationMethodNotAllowed"));
        assertThat(refused.text("detail")).contains("Only users authenticated via eIDAS can upload this document");

        STUBS.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlPathMatching("/t1auth/eidas/.*"))
                .atPriority(1)
                .willReturn(com.github.tomakehurst.wiremock.client.WireMock.okJson("[1,2]")));
        assertThat(post_(e, "/v1/onboardingRequests/" + id + "/documents/" + eid + "/eidasAttributes", null)
                        .status())
                .isEqualTo(503);
    }

    @Test
    void deleteUserMarksAndJobDeletesOpenRequests() throws Exception {
        template("CONSUMER", List.of());
        User a = applicant();
        JsonNode r = createRequest(a, "Leaving " + UUID.randomUUID(), "CONSUMER");
        Answer session = get_(a, "/tier1/v2/user");
        assertThat(session.status()).isEqualTo(200);
        assertThat(session.body().get("username").asString()).isEqualTo(a.username());
        assertThat(call(a, HttpMethod.DELETE, "/tier1/v2/user", null).status()).isEqualTo(204);
        for (int i = 0;
                i < 80
                        && get_(NOTARY, "/v1/onboardingRequests/" + r.get("id").asString())
                                        .status()
                                != 404;
                i++) {
            Thread.sleep(100);
        }
        assertThat(get_(NOTARY, "/v1/onboardingRequests/" + r.get("id").asString())
                        .status())
                .isEqualTo(404);
        STUBS.verify(deleteRequestedFor(urlPathEqualTo("/admin/realms/simpl/users/" + a.sub())));
    }

    @Test
    void expiryRejectsAndRetentionDeletes() throws Exception {
        template("CONSUMER", List.of());
        User a = applicant();
        JsonNode r = createRequest(a, "Sleepy " + UUID.randomUUID(), "CONSUMER");
        String id = r.get("id").asString();
        call(
                NOTARY,
                HttpMethod.PATCH,
                "/v1/onboardingRequests/" + id,
                Map.of("expirationTimeframe", 1, "expirationTimeframeTimeUnit", "HOUR"));
        JsonNode expired = awaitStatus(a, id, s -> s.equals("REJECTED"));
        assertThat(status(expired)).isEqualTo("REJECTED");
        assertThat(expired.get("rejectionCause").asString()).isEqualTo("Closed due to inactivity");
        // retention period PT2S: the request and then the account are deleted
        for (int i = 0; i < 80 && get_(NOTARY, "/v1/onboardingRequests/" + id).status() != 404; i++) {
            Thread.sleep(100);
        }
        assertThat(get_(NOTARY, "/v1/onboardingRequests/" + id).status()).isEqualTo(404);
        STUBS.verify(deleteRequestedFor(urlPathEqualTo("/admin/realms/simpl/users/" + a.sub())));
    }
}
