package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class JobsIT extends IntegrationTestBase {

    private static final String R = "/v1/onboardingRequests/";

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    /** SIMPL-12206, D7: an evaluation that does not finish in time is finished by the stuck-evaluation job. */
    @Test
    void stuckEvaluationIsFinishedByTheJob() throws Exception {
        freshTemplate("CONSUMER", "[" + pdfDocTemplate("Doc", false) + "]", 1000, "YEAR");
        String a = applicant("stuck");
        JsonNode r = createRequest(a, "CONSUMER", "Stuck " + UUID.randomUUID());
        String id = r.get("id").asString();
        // Simulate a crash during the evaluation: the request is left in EVALUATING for an hour.
        jdbc.update("update onboarding_request set status = 'EVALUATING', last_status_update_at = now() - interval '1 hour'"
                + " where id = ?::uuid", id);
        JsonNode done = null;
        for (int i = 0; i < 300; i++) {
            done = get(R + id, a).body();
            if (!status(done).equals("EVALUATING")) {
                break;
            }
            Thread.sleep(100);
        }
        assertThat(status(done)).isEqualTo("IN_REVIEW");
    }

    @Test
    void idleRequestsExpireAndRejectedOnesAreRemoved() throws Exception {
        freshTemplate("CONSUMER", "[" + pdfDocTemplate("Doc", false) + "]", 1, "HOUR");
        String a = applicant("idle");
        JsonNode r = createRequest(a, "CONSUMER", "Idle " + UUID.randomUUID());
        String id = r.get("id").asString();
        // one HOUR lasts one second in the tests; the job runs every second
        JsonNode expired = waitFor(id, a, n -> n.get("status") != null && status(n).equals("REJECTED"));
        assertThat(expired.get("rejectionCause").asString()).isEqualTo("Closed due to inactivity");
        // retention period is two seconds in the tests: the request disappears, the account goes first
        for (int i = 0; i < 100 && get(R + id, a).status() != 404; i++) {
            Thread.sleep(100);
        }
        assertThat(get(R + id, a).status()).isEqualTo(404);
        verify(keycloak, timeout(5000).atLeastOnce()).deleteApplicant(anyString());
    }

    @Test
    void zeroTimeframeNeverExpires() throws Exception {
        freshTemplate("CONSUMER", "[" + pdfDocTemplate("Doc", false) + "]", 0, "HOUR");
        String a = applicant("forever");
        JsonNode r = createRequest(a, "CONSUMER", "Forever " + UUID.randomUUID());
        Thread.sleep(2500);
        assertThat(status(get(R + r.get("id").asString(), a).body())).isEqualTo("IN_PROGRESS");
    }

    @Test
    void deletedAccountsLoseTheirOpenRequests() throws Exception {
        freshTemplate("CONSUMER", "[" + pdfDocTemplate("Doc", false) + "]", 1000, "YEAR");
        String sub = "leaving-" + UUID.randomUUID();
        String a = token(sub, "leaving", java.util.List.of("APPLICANT"), null);
        JsonNode r = createRequest(a, "CONSUMER", "Leaving " + UUID.randomUUID());
        assertThat(delete("/tier1/v2/user", a).status()).isEqualTo(204);
        assertThat(delete("/tier1/v2/user", a).status()).isEqualTo(204);
        String id = r.get("id").asString();
        for (int i = 0; i < 100 && get(R + id, NOTARY).status() != 404; i++) {
            Thread.sleep(100);
        }
        assertThat(get(R + id, NOTARY).status()).isEqualTo(404);
        verify(keycloak, timeout(5000).atLeastOnce()).deleteApplicant(sub);
    }
}
