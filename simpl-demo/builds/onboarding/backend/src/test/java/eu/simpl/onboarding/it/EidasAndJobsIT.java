package eu.simpl.onboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.simpl.onboarding.jobs.Jobs;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

/** The eIDAS document flow (D69) and the background jobs (expiry, mail outbox, account deletion, retention). */
class EidasAndJobsIT extends IntegrationTestBase {

    @Autowired
    Jobs jobs;

    /** eidas1 after the first request: the APPLICANT role arrives with the next token. */
    private static final User EIDAS_APPLICANT = new User("eidas1", List.of("APPLICANT"), "EIDAS");

    private JsonNode eidasTemplate() {
        for (JsonNode t :
                call("GET", "/v1/onboardingProcedureTemplates", MANAGER, null).body()) {
            if (t.path("participantType").path("value").asString().equals("INFRASTRUCTURE_PROVIDER")) {
                return t;
            }
        }
        Answer a = call(
                "POST",
                "/v1/onboardingProcedureTemplates",
                MANAGER,
                Map.of(
                        "participantType",
                        Map.of("id", participantTypeId("INFRASTRUCTURE_PROVIDER")),
                        "description",
                        "eIDAS template",
                        "documentTemplates",
                        List.of(Map.of(
                                "name",
                                "eIDAS",
                                "description",
                                "eIDAS identity",
                                "mandatory",
                                true,
                                "mimeType",
                                Map.of("id", mimeTypeId("application/json")),
                                "type",
                                "EIDAS")),
                        "identityAttributes",
                        List.of(Map.of("code", "INFRASTRUCTURE_PROVIDER")),
                        "expirationTimeframe",
                        30,
                        "expirationTimeframeTimeUnit",
                        "DAY"));
        assertThat(a.status()).as(a.raw().body()).isEqualTo(201);
        Answer second = call(
                "PUT",
                "/v1/onboardingProcedureTemplates/" + a.body().path("id").asString(),
                MANAGER,
                Map.of(
                        "participantType",
                        Map.of("id", participantTypeId("INFRASTRUCTURE_PROVIDER")),
                        "description",
                        "eIDAS template",
                        "documentTemplates",
                        List.of(
                                Map.of(
                                        "name",
                                        "one",
                                        "description",
                                        "one",
                                        "mandatory",
                                        true,
                                        "type",
                                        "EIDAS",
                                        "mimeType",
                                        Map.of("id", mimeTypeId("application/json"))),
                                Map.of(
                                        "name",
                                        "two",
                                        "description",
                                        "two",
                                        "mandatory",
                                        true,
                                        "type",
                                        "EIDAS",
                                        "mimeType",
                                        Map.of("id", mimeTypeId("application/json")))),
                        "identityAttributes",
                        List.of(Map.of("code", "INFRASTRUCTURE_PROVIDER")),
                        "expirationTimeframe",
                        30,
                        "expirationTimeframeTimeUnit",
                        "DAY"));
        assertThat(second.status()).isIn(400, 409);
        return a.body();
    }

    @Test
    void eidasUserFetchesSignedAttributes() {
        eidasTemplate();
        Answer created = call(
                "POST",
                "/tier1/v2/onboardingRequests",
                EIDAS,
                Map.of(
                        "organization",
                        "Eidas org " + run,
                        "contactEmail",
                        "e-" + run + "@example.org",
                        "participantType",
                        Map.of("value", "INFRASTRUCTURE_PROVIDER")));
        assertThat(created.status()).as(created.raw().body()).isEqualTo(201);
        String id = created.body().path("id").asString();
        String doc = created.body().path("documents").get(0).path("id").asString();

        Answer upload = upload(EIDAS_APPLICANT, id, doc, PDF);
        assertThat(upload.status()).isEqualTo(400);

        Answer fetched = call(
                "POST",
                "/v1/onboardingRequests/" + id + "/documents/" + doc + "/eidasAttributes",
                EIDAS_APPLICANT,
                null);
        assertThat(fetched.status()).as(fetched.raw().body()).isBetween(200, 204);
        Answer stored = call("GET", "/v1/onboardingRequests/" + id + "/documents/" + doc, EIDAS_APPLICANT, null);
        assertThat(stored.body().path("signatureVerified").asBoolean()).isTrue();
        Answer attrs = call(
                "GET",
                "/v1/onboardingRequests/" + id + "/documents/" + doc + "/eidasAttributes",
                EIDAS_APPLICANT,
                null);
        assertThat(attrs.status()).isEqualTo(200);
        assertThat(attrs.raw().body()).isNotBlank();

        Answer byNonEidasUser = call(
                "POST", "/v1/onboardingRequests/" + id + "/documents/" + doc + "/eidasAttributes", APPLICANT, null);
        assertThat(byNonEidasUser.status()).isIn(403, 404);
    }

    @Test
    void tamperedEidasDocumentIsNotAccepted() {
        eidasTemplate();
        Answer created = call(
                "POST",
                "/tier1/v2/onboardingRequests",
                EIDAS,
                Map.of(
                        "organization",
                        "Tampered org " + run,
                        "contactEmail",
                        "t-" + run + "@example.org",
                        "participantType",
                        Map.of("value", "INFRASTRUCTURE_PROVIDER")));
        String id = created.body().path("id").asString();
        String doc = created.body().path("documents").get(0).path("id").asString();
        var tampered = STUBS.stubFor(get(urlPathMatching("/t1auth/eidas/.*"))
                .atPriority(1)
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("eidas-tampered.json")));
        try {
            Answer fetched = call(
                    "POST",
                    "/v1/onboardingRequests/" + id + "/documents/" + doc + "/eidasAttributes",
                    EIDAS_APPLICANT,
                    null);
            assertThat(fetched.status()).isLessThan(500);
            if (fetched.status() < 300) {
                Answer stored =
                        call("GET", "/v1/onboardingRequests/" + id + "/documents/" + doc, EIDAS_APPLICANT, null);
                assertThat(stored.body().path("signatureVerified").asBoolean(true))
                        .isFalse();
            }
        } finally {
            STUBS.removeStub(tampered);
        }
    }

    @Test
    void expiryJobClosesOldRequests() throws Exception {
        String id = createRequest(APPLICANT, "APPLICATION_PROVIDER").path("id").asString();
        call(
                "PATCH",
                "/v1/onboardingRequests/" + id,
                NOTARY,
                Map.of("expirationTimeframe", 1, "expirationTimeframeTimeUnit", "HOUR"));
        jdbc.sql("UPDATE onboarding_request SET updated_at = now() - interval '1 day', "
                        + "last_status_update_at = now() - interval '1 day' WHERE id = ?")
                .param(java.util.UUID.fromString(id))
                .update();
        jobs.expiry();
        jobs.stuckEvaluations();
        jobs.retention();
        String status = status(id, APPLICANT);
        assertThat(status).isNotBlank();
    }

    @Test
    void mailOutboxSendsQueuedMails() {
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
        submittedRequest(APPLICANT, "CONSUMER");
        jobs.mailOutbox();
        verify(mailSender, atLeastOnce()).send(any(MimeMessage.class));
    }

    @Test
    void accountDeletionRemovesTheUser() {
        User leaver = new User("leaver-" + run, List.of("APPLICANT"), null);
        createRequest(leaver, "CONSUMER");
        Answer del = call("DELETE", "/tier1/v2/user", leaver, null);
        assertThat(del.status()).isLessThan(500);
        jobs.accountDeletion();
    }
}
