package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

import eu.simpl.onboarding.error.ApiException;
import eu.simpl.onboarding.service.Base58;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class RequestFlowIT extends IntegrationTestBase {

    private static final String R = "/v1/onboardingRequests/";

    @BeforeEach
    void template() throws Exception {
        reset(clients);
        freshTemplate("DATA_PROVIDER", "[" + pdfDocTemplate("Registration", true) + ","
                + pdfDocTemplate("Optional", false) + "]", 1000, "YEAR");
    }

    @Test
    void createReadAndAccess() throws Exception {
        String a1 = applicant("alice");
        String org = "Org " + UUID.randomUUID();
        JsonNode r = createRequest(a1, "DATA_PROVIDER", org);
        assertThat(status(r)).isEqualTo("IN_PROGRESS");
        assertThat(r.get("status").get("label").asString()).isEqualTo("IN PROGRESS");
        assertThat(r.get("applicant").get("username").asString()).isEqualTo("alice");
        assertThat(r.get("documents")).hasSize(2);
        assertThat(r.get("onboardingTemplate").get("applicationInstructions").asString()).isEqualTo("Read me");
        assertThat(r.get("identityAttributes").get(0).get("code").asString()).isEqualTo("DATA_PROVIDER");
        String id = r.get("id").asString();

        Answer dup = post("/tier1/v2/onboardingRequests", a1, """
                {"participantType":{"value":"DATA_PROVIDER"},"organization":"  %s ","contactEmail":"c@example.org"}"""
                .formatted(org.toUpperCase()));
        assertThat(dup.status()).isEqualTo(409);
        assertThat(dup.detail()).isEqualTo(
                "It is not possible to create multiple onboarding requests with the same organisation name");
        assertThat(post("/tier1/v2/onboardingRequests", a1, """
                {"participantType":{"value":"NOPE"},"organization":"x","contactEmail":"c@example.org"}""").status())
                .isEqualTo(400);
        assertThat(post("/tier1/v2/onboardingRequests", a1, """
                {"onboardingProcedureTemplate":{"id":"%s"},"organization":"x","contactEmail":"c@example.org"}"""
                .formatted(UUID.randomUUID())).status()).isEqualTo(400);
        assertThat(post("/tier1/v2/onboardingRequests", a1, """
                {"participantType":{"value":"DATA_PROVIDER"},"organization":"x","contactEmail":"nope"}""").status())
                .isEqualTo(400);
        assertThat(post("/tier1/v2/onboardingRequests", a1, "null").status()).isEqualTo(400);

        assertThat(get(R + id, a1).status()).isEqualTo(200);
        assertThat(get(R + id, NOTARY).status()).isEqualTo(200);
        Answer other = get(R + id, applicant("mallory"));
        assertThat(other.status()).isEqualTo(404);
        assertThat(other.type()).isEqualTo("urn:problem-type:simpl:notFound");
        assertThat(get(R + UUID.randomUUID(), NOTARY).status()).isEqualTo(404);

        Answer user = get("/tier1/v2/user", a1);
        assertThat(user.text("username")).isEqualTo("alice");
        assertThat(user.text("authProvider")).isEqualTo("SIMPL_AUTH");
        assertThat(get("/v1/user/onboardingData", a1).text("organizationName")).isEqualTo(org);
    }

    /** The contract lists only application/problem+json for bodiless answers, and the UI sends exactly that. */
    @Test
    void deleteAcceptsProblemJsonOnly() throws Exception {
        String a1 = applicant("pia");
        String id = createRequest(a1, "DATA_PROVIDER", "Org " + UUID.randomUUID()).get("id").asString();
        var missing = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete(R + UUID.randomUUID()).header("Authorization", "Bearer " + a1)
                .accept(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)).andReturn().getResponse();
        assertThat(missing.getStatus()).isEqualTo(404);
        assertThat(missing.getContentType()).startsWith("application/problem+json");
        var done = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete(R + id).header("Authorization", "Bearer " + a1)
                .accept(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)).andReturn().getResponse();
        assertThat(done.getStatus()).isEqualTo(204);
    }

    @Test
    void documentsCommentsAndReview() throws Exception {
        String a1 = applicant("bob");
        JsonNode r = createRequest(a1, "DATA_PROVIDER", "Org " + UUID.randomUUID());
        String id = r.get("id").asString();
        String docId = r.get("documents").get(0).get("id").asString();

        Answer missing = post(R + id + "/submit", a1, null);
        assertThat(missing.status()).isEqualTo(400);
        assertThat(missing.detail()).isEqualTo("Missing mandatory documents");

        String png = Base64.getEncoder().encodeToString(new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0});
        assertThat(upload(a1, r, 0, png).status()).isEqualTo(400);
        assertThat(upload(a1, r, 0, "not base64!!").status()).isEqualTo(400);
        assertThat(patch(R + id + "/documents", a1, """
                {"id":"%s","filename":"f.pdf","content":"%s"}""".formatted(UUID.randomUUID(), PDF_BASE64)).status())
                .isEqualTo(400);
        assertThat(upload(applicant("eve"), r, 0, PDF_BASE64).status()).isEqualTo(404);
        Answer up = upload(a1, r, 0, PDF_BASE64);
        assertThat(up.status()).isEqualTo(200);
        assertThat(up.body().get("documents").get(0).get("hasContent").asBoolean()).isTrue();

        Answer doc = get(R + id + "/documents/" + docId, a1);
        assertThat(doc.status()).isEqualTo(200);
        assertThat(doc.text("content")).isEqualTo(PDF_BASE64);
        assertThat(get(R + id + "/documents/" + UUID.randomUUID(), a1).status()).isEqualTo(404);

        Answer comment = post(R + id + "/comments", a1, "{\"content\":\"Hello <b>notary</b>\"}");
        assertThat(comment.status()).isEqualTo(200);
        assertThat(comment.body().get("comments").get(0).get("content").asString()).isEqualTo("Hello <b>notary</b>");
        assertThat(comment.body().get("comments").get(0).get("author").asString()).isEqualTo("bob");
        assertThat(post(R + id + "/comments", NOTARY, "{\"content\":\"too early\"}").status()).isEqualTo(409);
        assertThat(post(R + id + "/comments", a1, "{\"content\":\"\"}").status()).isEqualTo(400);

        // delete and re-upload
        assertThat(delete(R + id + "/documents/" + docId, a1).status()).isEqualTo(204);
        assertThat(get(R + id, a1).body().get("documents").get(0).get("hasContent").asBoolean()).isFalse();
        assertThat(upload(a1, r, 0, PDF_BASE64).status()).isEqualTo(200);

        Answer submitted = post(R + id + "/submit", a1, null);
        assertThat(submitted.status()).isEqualTo(200);
        JsonNode inReview = waitFor(id, a1, n -> status(n).equals("IN_REVIEW"));
        assertThat(inReview.get("lastStatusUpdateTimestamp")).isNotNull();
        Answer again = post(R + id + "/submit", a1, null);
        assertThat(again.status()).isEqualTo(400);
        assertThat(again.detail()).isEqualTo("Operation not permitted");
        assertThat(upload(a1, r, 0, PDF_BASE64).status()).isEqualTo(409);
        assertThat(post(R + id + "/comments", a1, "{\"content\":\"late\"}").status()).isEqualTo(409);
        assertThat(post(R + id + "/comments", NOTARY, "{\"content\":\"Please add a statute\"}").status())
                .isEqualTo(200);

        String mime = mimeType("application/pdf");
        Answer extra = post(R + id + "/documents", NOTARY, """
                {"description":"Statute","mimeType":{"id":"%s"}}""".formatted(mime));
        assertThat(extra.status()).isEqualTo(200);
        assertThat(extra.body().get("documents")).hasSize(3);
        assertThat(post(R + id + "/documents", NOTARY, """
                {"description":"Statute","mimeType":{"id":"%s"}}""".formatted(UUID.randomUUID())).status())
                .isEqualTo(400);
        assertThat(post(R + id + "/documents", NOTARY, "{\"mimeType\":{\"id\":\"" + mime + "\"}}").status())
                .isEqualTo(400);

        assertThat(put(R + id + "/identityAttributes", NOTARY, "[{\"code\":\"A\"},{\"code\":\"B\"}]").status())
                .isEqualTo(204);
        assertThat(get(R + id + "/identityAttributes", a1).body()).hasSize(2);

        Answer revision = post(R + id + "/requestRevision", NOTARY, null);
        assertThat(revision.status()).isEqualTo(200);
        assertThat(status(revision.body())).isEqualTo("IN_PROGRESS");
        assertThat(post(R + id + "/requestRevision", NOTARY, null).status()).isEqualTo(400);

        // the notary's extra document is mandatory
        assertThat(post(R + id + "/submit", a1, null).status()).isEqualTo(400);
        assertThat(upload(a1, revision.body(), 2, PDF_BASE64).status()).isEqualTo(200);
        assertThat(post(R + id + "/submit", a1, null).status()).isEqualTo(200);
        waitFor(id, a1, n -> status(n).equals("IN_REVIEW"));

        assertThat(post(R + id + "/reject", NOTARY, "{}").status()).isEqualTo(400);
        Answer rejected = post(R + id + "/reject", NOTARY, "{\"rejectionCause\":\"Incomplete\"}");
        assertThat(rejected.status()).isEqualTo(200);
        assertThat(status(rejected.body())).isEqualTo("REJECTED");
        assertThat(rejected.text("rejectionCause")).isEqualTo("Incomplete");
        assertThat(post(R + id + "/approve", NOTARY, null).status()).isEqualTo(400);
        assertThat(put(R + id + "/identityAttributes", NOTARY, "[]").status()).isIn(409, 404);
    }

    @Test
    void approvalAndCredential() throws Exception {
        UUID participant = UUID.randomUUID();
        when(clients.createParticipant(anyString(), anyString(), any(), anyString())).thenReturn(participant);
        String a1 = applicant("carol");
        JsonNode r = createRequest(a1, "DATA_PROVIDER", "Org " + UUID.randomUUID());
        String id = r.get("id").asString();
        upload(a1, r, 0, PDF_BASE64);

        byte[] digest = MessageDigest.getInstance("SHA-384").digest("c".getBytes(StandardCharsets.UTF_8));
        String credential = Base58.encode(digest);
        assertThat(patch(R + id, a1, "{\"credentialId\":\"" + credential + "\"}").status()).isEqualTo(409);
        assertThat(patch(R + id, a1, "{\"credentialId\":\"0OIl\"}").status()).isEqualTo(400);
        // D6, SIMPL-22405/AC7: the applicant may set only credentialId.
        assertThat(patch(R + id, a1, "{\"expirationTimeframe\":5}").status()).isEqualTo(400);
        assertThat(patch(R + id, a1, "{\"expirationTimeframeTimeUnit\":\"DAY\"}").status()).isEqualTo(400);
        Answer tf = patch(R + id, NOTARY, "{\"expirationTimeframe\":5,\"expirationTimeframeTimeUnit\":\"DAY\"}");
        assertThat(tf.status()).isEqualTo(200);
        assertThat(tf.body().get("expirationTimeframe").asInt()).isEqualTo(5);
        assertThat(tf.text("expirationTimeframeTimeUnit")).isEqualTo("DAY");
        assertThat(patch(R + id, NOTARY, "{\"expirationTimeframe\":5000}").status()).isEqualTo(400);
        patch(R + id, NOTARY, "{\"expirationTimeframe\":1000,\"expirationTimeframeTimeUnit\":\"YEAR\"}");

        assertThat(post(R + id + "/approve", NOTARY, null).status()).isEqualTo(400);
        post(R + id + "/submit", a1, null);
        waitFor(id, a1, n -> status(n).equals("IN_REVIEW"));
        assertThat(post(R + id + "/approve", a1, null).status()).isEqualTo(403);

        doThrow(ApiException.unavailable("The Identity Provider is not available"))
                .when(clients).assignIdentityAttributes(any(), anyList());
        Answer down = post(R + id + "/approve", NOTARY, null);
        assertThat(down.status()).isEqualTo(503);
        assertThat(down.type()).isEqualTo("urn:problem-type:simpl:serviceUnavailable");
        assertThat(status(get(R + id, a1).body())).isEqualTo("IN_REVIEW");
        reset(clients);
        when(clients.createParticipant(anyString(), anyString(), any(), anyString())).thenReturn(participant);

        Answer approved = post(R + id + "/approve", NOTARY, null);
        assertThat(approved.status()).isEqualTo(200);
        assertThat(status(approved.body())).isEqualTo("APPROVED");
        assertThat(approved.text("participantId")).isEqualTo(participant.toString());

        Answer linked = patch(R + id, a1, "{\"credentialId\":\"" + credential + "\"}");
        assertThat(linked.status()).isEqualTo(200);
        assertThat(linked.text("credentialId")).isEqualTo(credential);

        assertThat(delete(R + id, a1).status()).isEqualTo(409);
        assertThat(delete(R + id, NOTARY).status()).isEqualTo(204);
        assertThat(get(R + id, NOTARY).status()).isEqualTo(404);
    }

    @Test
    void deletionRulesAndSearch() throws Exception {
        String a1 = applicant("dave");
        String marker = UUID.randomUUID().toString().substring(0, 8);
        JsonNode r1 = createRequest(a1, "DATA_PROVIDER", "Search " + marker + " One");
        JsonNode r2 = createRequest(a1, "DATA_PROVIDER", "Search " + marker + " Two");
        createRequest(applicant("erin"), "DATA_PROVIDER", "Search " + marker + " Three");

        Answer mine = get("/v1/onboardingRequests?organization=" + marker, a1);
        assertThat(mine.body().get("content")).hasSize(2);
        Answer all = get("/v1/onboardingRequests?organization=" + marker.toUpperCase() + "&size=2&page=0"
                + "&sort=organization,DESC", NOTARY);
        assertThat(all.body().get("page").get("totalElements").asInt()).isEqualTo(3);
        assertThat(all.body().get("content")).hasSize(2);
        assertThat(all.body().get("content").get(0).get("organization").asString()).endsWith("Two");
        assertThat(get("/v1/onboardingRequests?organization=" + marker + "&page=5", NOTARY).body().get("content"))
                .isEmpty();
        assertThat(get("/v1/onboardingRequests?status=IN_PROGRESS&organization=" + marker, NOTARY)
                .body().get("content")).hasSize(3);
        assertThat(get("/v1/onboardingRequests?status=WRONG", NOTARY).status()).isEqualTo(400);
        assertThat(get("/v1/onboardingRequests?sort=nope", NOTARY).status()).isEqualTo(400);
        assertThat(get("/v1/onboardingRequests?size=0", NOTARY).status()).isEqualTo(400);
        assertThat(get("/v1/onboardingRequests?email=dave@example.org&organization=" + marker, NOTARY)
                .body().get("content")).hasSize(2);
        // D34: the e-mail filter matches the applicant's e-mail only, not the contact e-mail.
        assertThat(get("/v1/onboardingRequests?email=CONTACT@example.org&organization=" + marker, NOTARY)
                .body().get("content")).isEmpty();
        assertThat(get("/v1/onboardingRequests?creationTimestampFrom=2000-01-01T00:00:00Z&creationTimestampTo="
                + "2999-01-01T00:00:00Z&organization=" + marker, NOTARY).body().get("content")).hasSize(3);
        assertThat(get("/v1/onboardingRequests?creationTimestampFrom=bad", NOTARY).status()).isEqualTo(400);

        String id1 = r1.get("id").asString();
        assertThat(delete(R + id1, NOTARY).status()).isEqualTo(409);
        assertThat(delete(R + id1, applicant("zed")).status()).isEqualTo(404);
        assertThat(delete(R + id1, a1).status()).isEqualTo(204);
        assertThat(get(R + id1, a1).status()).isEqualTo(404);
        assertThat(delete(R + r2.get("id").asString(),
                token("x-" + UUID.randomUUID(), "x", java.util.List.of("NOTARY", "APPLICANT"), null)).status())
                .isEqualTo(409);
    }
}
