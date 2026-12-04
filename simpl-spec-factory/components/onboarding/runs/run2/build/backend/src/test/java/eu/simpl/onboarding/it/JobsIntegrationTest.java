package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;

/**
 * The background jobs (D12 expiry, D13 retention and account deletion, D71 mail outbox) with short intervals. The
 * context is closed after the class so its fast jobs never touch the data of other test classes.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class JobsIntegrationTest extends IntegrationBase {

    @DynamicPropertySource
    static void fastJobs(DynamicPropertyRegistry r) {
        for (String job : List.of("mail", "expiry", "stuck", "retention", "account-deletion")) {
            r.add("onboarding." + job + "-job-interval", () -> "PT1S");
        }
        r.add("onboarding.expiry-hour-length", () -> "PT0.2S");
        r.add("onboarding.retention-period", () -> "PT1S");
    }

    private static final String PDF = Base64.getEncoder().encodeToString("%PDF-1.4\n%%EOF\n".getBytes());

    private JsonNode consumerRequest(String token, String organisation) {
        boolean exists = false;
        for (JsonNode t : get("/v1/onboardingProcedureTemplates", MANAGER).body()) {
            exists |= "CONSUMER".equals(t.path("participantType").path("value").asString());
        }
        if (!exists) {
            assertThat(call("POST", "/v1/onboardingProcedureTemplates", MANAGER, Map.of(
                    "participantType", Map.of("id", "8c6b2d1a-5f3e-4a77-8d2c-000000000001"),
                    "documentTemplates", List.of(Map.of("name", "Statutes", "description", "Company statutes",
                            "mandatory", true, "mimeType", Map.of("id", "6f1c0a2e-0d5b-4c1e-9a51-000000000001"),
                            "type", "UPLOAD")),
                    "identityAttributes", List.of(Map.of("code", "CONSUMER")),
                    "expirationTimeframe", 30, "expirationTimeframeTimeUnit", "DAY")).status()).isIn(201, 409);
        }
        Res r = call("POST", "/tier1/v2/onboardingRequests", token, Map.of("organization", organisation,
                "contactEmail", "jobs@example.org", "participantType", Map.of("value", "CONSUMER")));
        assertThat(r.status()).as(r.raw()).isEqualTo(201);
        return r.body();
    }

    private static boolean eventually(BooleanSupplier condition) throws InterruptedException {
        for (int i = 0; i < 150; i++) {
            if (condition.getAsBoolean()) {
                return true;
            }
            Thread.sleep(100);
        }
        return false;
    }

    @Test
    void inactiveRequestExpires() throws Exception {
        String a = applicant("expiry-job-it");
        String id = consumerRequest(a, "Expiring Org").path("id").asString();
        Res patched = call("PATCH", "/v1/onboardingRequests/" + id, NOTARY,
                Map.of("expirationTimeframe", 1, "expirationTimeframeTimeUnit", "HOUR"));
        assertThat(patched.status()).as(patched.raw()).isEqualTo(200);
        assertThat(eventually(() -> "REJECTED".equals(get("/v1/onboardingRequests/" + id, a).body()
                .path("status").path("value").asString()))).isTrue();
        assertThat(get("/v1/onboardingRequests/" + id, a).body().path("rejectionCause").asString())
                .isEqualTo("Closed due to inactivity");
    }

    @Test
    void rejectedRequestIsRemovedAfterRetention() throws Exception {
        String a = applicant("retention-job-it");
        JsonNode r = consumerRequest(a, "Retained Org");
        String id = r.path("id").asString();
        call("PATCH", "/v1/onboardingRequests/" + id + "/documents", a,
                Map.of("id", r.path("documents").get(0).path("id").asString(), "filename", "s.pdf", "content", PDF));
        assertThat(call("POST", "/v1/onboardingRequests/" + id + "/submit", a, null).status()).isEqualTo(200);
        assertThat(call("POST", "/v1/onboardingRequests/" + id + "/reject", NOTARY,
                Map.of("rejectionCause", "Incomplete")).status()).isEqualTo(200);
        assertThat(eventually(() -> get("/v1/onboardingRequests/" + id, NOTARY).status() == 404)).isTrue();
    }

    @Test
    void deletedAccountLosesItsOpenRequests() throws Exception {
        String a = applicant("account-job-it");
        String id = consumerRequest(a, "Leaving Org").path("id").asString();
        assertThat(call("DELETE", "/tier1/v2/user", a, null).status()).isEqualTo(204);
        assertThat(call("DELETE", "/tier1/v2/user", a, null).status()).isEqualTo(204);
        assertThat(eventually(() -> get("/v1/onboardingRequests/" + id, NOTARY).status() == 404)).isTrue();
    }

    @LocalManagementPort
    int managementPort;

    @Test
    void jobMetricsAndProbesAreOnTheManagementPort() throws Exception {
        String[] last = {""};
        java.net.http.HttpRequest metrics = java.net.http.HttpRequest.newBuilder(
                java.net.URI.create("http://localhost:" + managementPort + "/metrics")).build();
        assertThat(eventually(() -> {
            try {
                java.net.http.HttpResponse<String> res = HTTP.send(metrics,
                        java.net.http.HttpResponse.BodyHandlers.ofString());
                last[0] = res.statusCode() + " " + res.body().substring(0, Math.min(300, res.body().length()));
                return res.body().contains("onboarding_job_runs_total");
            } catch (Exception e) {
                last[0] = e.toString();
                return false;
            }
        })).as(() -> managementPort + ": " + last[0]).isTrue();
        java.net.http.HttpResponse<String> ready = HTTP.send(java.net.http.HttpRequest.newBuilder(
                java.net.URI.create("http://localhost:" + managementPort + "/health/readiness")).build(),
                java.net.http.HttpResponse.BodyHandlers.ofString());
        assertThat(ready.statusCode()).isEqualTo(200);
    }
}
