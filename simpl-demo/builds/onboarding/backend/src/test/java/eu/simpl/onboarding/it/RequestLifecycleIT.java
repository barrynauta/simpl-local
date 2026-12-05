package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** The onboarding request lifecycle of BP03A through the public API. */
class RequestLifecycleIT extends IntegrationTestBase {

    @Test
    void applicantCreatesUploadsSubmitsAndNotaryApproves() {
        JsonNode created = createRequest(APPLICANT, "CONSUMER");
        String id = created.path("id").asString();
        assertThat(created.path("status").path("value").asString()).isEqualTo("IN_PROGRESS");
        assertThat(created.path("applicant").path("username").asString()).isEqualTo("applicant1");

        String slot = created.path("documents").get(0).path("id").asString();
        Answer uploaded = upload(APPLICANT, id, slot, PDF);
        assertThat(uploaded.status()).isEqualTo(200);

        Answer doc = call("GET", "/v1/onboardingRequests/" + id + "/documents/" + slot, APPLICANT, null);
        assertThat(doc.status()).isEqualTo(200);
        assertThat(Base64.getDecoder().decode(doc.body().path("content").asString()))
                .isEqualTo(PDF);

        Answer submitted = call("POST", "/v1/onboardingRequests/" + id + "/submit", APPLICANT, null);
        assertThat(submitted.status()).isEqualTo(200);
        assertThat(submitted.body().path("status").path("value").asString()).isEqualTo("IN_REVIEW");

        Answer list = call(
                "GET", "/v1/onboardingRequests?status=IN_REVIEW&size=100&sort=creationTimestamp,DESC", NOTARY, null);
        assertThat(list.status()).isEqualTo(200);
        assertThat(list.body().path("content").findValuesAsString("id")).contains(id);

        Answer comment = call(
                "POST", "/v1/onboardingRequests/" + id + "/comments", NOTARY, Map.of("content", "Looks fine " + run));
        assertThat(comment.status()).isBetween(200, 201);

        Answer approved = call("POST", "/v1/onboardingRequests/" + id + "/approve", NOTARY, null);
        assertThat(approved.status()).isEqualTo(200);
        assertThat(approved.body().path("status").path("value").asString()).isEqualTo("APPROVED");

        Answer again = call("POST", "/v1/onboardingRequests/" + id + "/approve", NOTARY, null);
        assertThat(again.status()).isBetween(400, 409);
    }

    @Test
    void notaryRejectsWithCauseAndRequestsRevision() {
        String id = submittedRequest(APPLICANT, "CONSUMER").path("id").asString();
        Answer revision = call("POST", "/v1/onboardingRequests/" + id + "/requestRevision", NOTARY, null);
        assertThat(revision.status()).isEqualTo(200);
        assertThat(revision.body().path("status").path("value").asString()).isEqualTo("IN_PROGRESS");

        call("POST", "/v1/onboardingRequests/" + id + "/submit", APPLICANT, null);
        Answer noCause = call("POST", "/v1/onboardingRequests/" + id + "/reject", NOTARY, Map.of());
        assertThat(noCause.status()).isEqualTo(400);
        Answer rejected = call(
                "POST",
                "/v1/onboardingRequests/" + id + "/reject",
                NOTARY,
                Map.of("rejectionCause", "Statute missing a signature"));
        assertThat(rejected.status()).isEqualTo(200);
        assertThat(rejected.body().path("status").path("value").asString()).isEqualTo("REJECTED");
        assertThat(rejected.body().path("rejectionCause").asString()).isEqualTo("Statute missing a signature");
    }

    @Test
    void submitWithoutMandatoryDocumentIsRefused() {
        String id = createRequest(APPLICANT, "CONSUMER").path("id").asString();
        Answer submit = call("POST", "/v1/onboardingRequests/" + id + "/submit", APPLICANT, null);
        assertThat(submit.status()).isBetween(400, 409);
        assertThat(submit.header("Content-Type")).startsWith("application/problem+json");
    }

    @Test
    void uploadChecksContentSizeAndSlot() {
        JsonNode created = createRequest(APPLICANT, "CONSUMER");
        String id = created.path("id").asString();
        String slot = created.path("documents").get(0).path("id").asString();
        assertThat(upload(APPLICANT, id, slot, "not a pdf".getBytes()).status()).isEqualTo(400);
        assertThat(upload(APPLICANT, id, java.util.UUID.randomUUID().toString(), PDF)
                        .status())
                .isEqualTo(400);
        Answer notBase64 = call(
                "PATCH",
                "/v1/onboardingRequests/" + id + "/documents",
                APPLICANT,
                Map.of("id", slot, "filename", "x.pdf", "content", "!!!!"));
        assertThat(notBase64.status()).isEqualTo(400);
        assertThat(upload(APPLICANT2, id, slot, PDF).status()).isEqualTo(404);

        Answer deleted = call("DELETE", "/v1/onboardingRequests/" + id + "/documents/" + slot, APPLICANT, null);
        assertThat(deleted.status()).isBetween(200, 204);
    }

    @Test
    void notaryAsksForAnAdditionalDocument() {
        String id = submittedRequest(APPLICANT, "CONSUMER").path("id").asString();
        Answer added = call(
                "POST",
                "/v1/onboardingRequests/" + id + "/documents",
                NOTARY,
                Map.of("description", "Bank statement", "mimeType", Map.of("id", mimeTypeId("application/pdf"))));
        assertThat(added.status()).isBetween(200, 201);
        Answer unknownMime = call(
                "POST",
                "/v1/onboardingRequests/" + id + "/documents",
                NOTARY,
                Map.of(
                        "description",
                        "Bank statement",
                        "mimeType",
                        Map.of("id", java.util.UUID.randomUUID().toString())));
        assertThat(unknownMime.status()).isEqualTo(400);
    }

    @Test
    void applicantUpdatesAndDeletesOwnRequest() {
        String id = createRequest(APPLICANT, "CONSUMER").path("id").asString();
        Answer other = call("GET", "/v1/onboardingRequests/" + id, APPLICANT2, null);
        assertThat(other.status()).isEqualTo(404);
        Answer patched = call(
                "PATCH",
                "/v1/onboardingRequests/" + id,
                NOTARY,
                Map.of("expirationTimeframe", 5, "expirationTimeframeTimeUnit", "DAY"));
        assertThat(patched.status()).isIn(200, 403, 409);
        Answer deleted = call("DELETE", "/v1/onboardingRequests/" + id, APPLICANT, null);
        assertThat(deleted.status()).isBetween(200, 204);
        assertThat(call("GET", "/v1/onboardingRequests/" + id, APPLICANT, null).status())
                .isEqualTo(404);
    }

    @Test
    void newUserBecomesApplicantWhenCreatingARequest() {
        ensureTemplate("CONSUMER");
        Answer a = call(
                "POST",
                "/tier1/v2/onboardingRequests",
                NEWUSER,
                Map.of(
                        "organization",
                        "New org " + run,
                        "contactEmail",
                        "new-" + run + "@example.org",
                        "participantType",
                        Map.of("value", "CONSUMER")));
        assertThat(a.status()).isEqualTo(201);
        Answer dup = call(
                "POST",
                "/tier1/v2/onboardingRequests",
                NEWUSER,
                Map.of(
                        "organization",
                        "New org " + run,
                        "contactEmail",
                        "new-" + run + "@example.org",
                        "participantType",
                        Map.of("value", "CONSUMER")));
        assertThat(dup.status()).isEqualTo(409);
        Answer badType = call(
                "POST",
                "/tier1/v2/onboardingRequests",
                NEWUSER,
                Map.of(
                        "organization",
                        "Other org " + run,
                        "contactEmail",
                        "x@example.org",
                        "participantType",
                        Map.of("value", "NOPE")));
        assertThat(badType.status()).isEqualTo(400);
    }

    @Test
    void searchFiltersAndPaging() {
        String id = createRequest(APPLICANT, "CONSUMER").path("id").asString();
        Answer mine = call("GET", "/v1/onboardingRequests?organization=" + run + "&page=0&size=5", APPLICANT, null);
        assertThat(mine.status()).isEqualTo(200);
        assertThat(mine.body().path("content").findValuesAsString("id")).contains(id);
        Answer far = call("GET", "/v1/onboardingRequests?page=99999999999999999999", APPLICANT, null);
        assertThat(far.status()).isEqualTo(200);
        assertThat(far.body().path("content").size()).isZero();
        assertThat(call("GET", "/v1/onboardingRequests?size=0", APPLICANT, null).status())
                .isEqualTo(400);
        assertThat(call("GET", "/v1/onboardingRequests?sort=nope,ASC", APPLICANT, null)
                        .status())
                .isEqualTo(400);
        assertThat(call("GET", "/v1/onboardingRequests?status=NOPE", NOTARY, null)
                        .status())
                .isEqualTo(400);
        Answer dates = call(
                "GET",
                "/v1/onboardingRequests?creationTimestampFrom=2020-01-01T00:00:00Z"
                        + "&updateTimestampTo=2999-01-01T00:00:00Z&email=example.org",
                NOTARY,
                null);
        assertThat(dates.status()).isEqualTo(200);
    }

    @Test
    void identityAttributesOfARequest() {
        String id = submittedRequest(APPLICANT, "CONSUMER").path("id").asString();
        Answer read = call("GET", "/v1/onboardingRequests/" + id + "/identityAttributes", NOTARY, null);
        assertThat(read.status()).isEqualTo(200);
        Answer put = call(
                "PUT",
                "/v1/onboardingRequests/" + id + "/identityAttributes",
                NOTARY,
                List.of(Map.of("code", "CONSUMER"), Map.of("code", "IDENTITY_VERIFIED")));
        assertThat(put.status()).isIn(200, 204);
        Answer unknown = call(
                "PUT",
                "/v1/onboardingRequests/" + id + "/identityAttributes",
                NOTARY,
                List.of(Map.of("code", "NOT_A_CODE")));
        assertThat(unknown.status()).isEqualTo(400);
    }

    @Test
    void tier1UserEndpoints() {
        Answer user = call("GET", "/tier1/v2/user", APPLICANT, null);
        assertThat(user.status()).isLessThan(500);
    }
}
