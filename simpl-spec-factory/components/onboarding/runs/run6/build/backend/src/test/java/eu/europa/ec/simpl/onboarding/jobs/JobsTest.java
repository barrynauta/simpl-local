package eu.europa.ec.simpl.onboarding.jobs;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.onboarding.support.IntegrationTest;
import eu.europa.ec.simpl.onboarding.support.Tokens;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;

/** Jobs walk the whole backlog: the page size is 5 here, and more items than that fail. */
class JobsTest extends IntegrationTest {

    @Autowired
    Jobs jobs;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void template() throws Exception {
        ensureTemplate(APP_PROVIDER, doc("Statute", false, "UPLOAD"));
    }

    private String request(String app) throws Exception {
        return createRequest(app, APP_PROVIDER, unique("Org")).get("id").asString();
    }

    private String status(String id) {
        List<String> s = jdbc.queryForList(
                "select status from onboarding_request where id = ?", String.class, UUID.fromString(id));
        return s.isEmpty() ? null : s.get(0);
    }

    @Test
    void expiryRejectsEveryExpiredRequest() throws Exception {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            String id = request(Tokens.applicant(unique("exp")));
            callJson(
                    HttpMethod.PATCH,
                    "/v1/onboardingRequests/" + id,
                    Tokens.notary(),
                    Map.of("expirationTimeframe", 0),
                    200);
            ids.add(id);
        }
        String fresh = request(Tokens.applicant(unique("fresh")));
        assertThat(jobs.expiryRun(Instant.now().plusSeconds(1))).isGreaterThanOrEqualTo(7);
        for (String id : ids) {
            JsonNode r = get("/v1/onboardingRequests/" + id, Tokens.notary());
            assertThat(r.get("status").get("value").asString()).isEqualTo("REJECTED");
            assertThat(r.get("rejectionCause").asString()).isEqualTo("Closed due to inactivity");
        }
        assertThat(status(fresh)).isEqualTo("IN_PROGRESS");
        jobs.expiry();
    }

    @Test
    void stuckEvaluationsGoToReview() throws Exception {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            String id = request(Tokens.applicant(unique("stuck")));
            jdbc.update(
                    "update onboarding_request set status = 'EVALUATING', last_status_update_at = ? where id = ?",
                    Timestamp.from(Instant.now().minus(2, ChronoUnit.HOURS)),
                    UUID.fromString(id));
            ids.add(id);
        }
        assertThat(jobs.stuckRun(Instant.now())).isGreaterThanOrEqualTo(6);
        for (String id : ids) {
            assertThat(status(id)).isEqualTo("IN_REVIEW");
        }
        jobs.stuck();
    }

    @Test
    void retentionSkipsFailingAccountsAndDeletesTheRest() throws Exception {
        List<String> failing = new ArrayList<>();
        List<String> good = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            String user = unique("ret");
            String sub = UUID.nameUUIDFromBytes(user.getBytes()).toString();
            String id = request(Tokens.applicant(user));
            jdbc.update(
                    "update onboarding_request set status = 'REJECTED', last_status_update_at = ? where id = ?",
                    Timestamp.from(Instant.now().minus(40, ChronoUnit.DAYS)),
                    UUID.fromString(id));
            if (i < 6) {
                WIREMOCK.stubFor(delete(urlPathEqualTo("/admin/realms/onboarding/users/" + sub))
                        .atPriority(1)
                        .willReturn(aResponse().withStatus(500)));
                failing.add(id);
            } else {
                good.add(id);
            }
        }
        jobs.retentionRun(Instant.now());
        for (String id : good) {
            assertThat(status(id)).isNull();
        }
        for (String id : failing) {
            assertThat(status(id)).isEqualTo("REJECTED");
        }
        jobs.retention();
    }

    @Test
    void accountDeletionSkipsFailingAccounts() throws Exception {
        List<String> failing = new ArrayList<>();
        String goodUser = unique("acc-good");
        String goodSub = UUID.nameUUIDFromBytes(goodUser.getBytes()).toString();
        String goodRequest = request(Tokens.applicant(goodUser));
        callJson(HttpMethod.DELETE, "/tier1/v2/user", Tokens.applicant(goodUser), null, 204);
        for (int i = 0; i < 6; i++) {
            String user = unique("acc-bad");
            String sub = UUID.nameUUIDFromBytes(user.getBytes()).toString();
            request(Tokens.applicant(user));
            callJson(HttpMethod.DELETE, "/tier1/v2/user", Tokens.applicant(user), null, 204);
            WIREMOCK.stubFor(delete(urlPathEqualTo("/admin/realms/onboarding/users/" + sub))
                    .atPriority(1)
                    .willReturn(aResponse().withStatus(503)));
            failing.add(sub);
        }
        jobs.accountDeletionRun();
        assertThat(status(goodRequest)).isNull();
        assertThat(jdbc.queryForObject("select count(*) from account_deletion where sub = ?", Integer.class, goodSub))
                .isZero();
        for (String sub : failing) {
            assertThat(jdbc.queryForObject("select attempts from account_deletion where sub = ?", Integer.class, sub))
                    .isEqualTo(1);
        }
        WIREMOCK.resetAll();
        defaultStubs();
        jobs.accountDeletion();
        assertThat(jdbc.queryForObject("select count(*) from account_deletion", Integer.class))
                .isZero();
    }
}
