package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OfferingTest extends BridgeTest {

    private static final String RECORD = OFFERINGS + "/.+";
    private static final String TIMEOUT = "\"delayMs\":700";
    private static final String DOWN = "\"status\":503";

    private static int creates() {
        return domeCalls("POST", OFFERINGS);
    }

    private static int patches() {
        return domeCalls("PATCH", RECORD);
    }

    private static List<LoggedRequest> lookUps() {
        return domeRequests("GET", OFFERINGS);
    }

    private static String status(String service, int index) {
        return held(service).get(index).path("lifecycleStatus").stringValue();
    }

    // ---- DOME-15: publish

    @Test
    @DisplayName("DOME-15/AC1, AC5, AC9, AC13, AC32: published once, audited twice, repeatable")
    void publishOnce() {
        connected();
        offering("svc-9").isProblem(404, "notFound");
        LOGS.clear();
        Answer accepted = publish("svc-1", "1.0").is(202);
        assertThat(accepted.text("state")).isEqualTo("PUBLISHING");
        assertThat(accepted.http().headers().firstValue("Location")).hasValue("/domeBridge/v1/offerings/svc-1");

        Answer done = awaitOffering("svc-1", "PUBLISHED");
        assertThat(done.text("href")).isEqualTo(DOME.baseUrl() + OFFERINGS + "/" + done.text("domeOfferingId"));
        assertThat(done.text("attempts")).isEqualTo("1");
        assertThat(done.text("environment")).isEqualTo("sandbox");
        assertThat(held("svc-1").getFirst().path("version").stringValue()).isEqualTo("1.0");
        await(() -> audit().size() == 2, BridgeTest::audit);
        assertThat(audit())
                .containsExactly(
                        "publisher1 publishOffering svc-1 accepted", "publisher1 publishOffering svc-1 success");

        assertThat(publish("svc-1", "1.0").is(200).text("state")).isEqualTo("PUBLISHED");
        publish("svc-1", "1.1").isProblem(409, "invalidState");
        assertThat(held("svc-1")).hasSize(1);
        assertThat(creates()).isEqualTo(1);
    }

    @Test
    @DisplayName("DOME-15/AC2, AC6, AC7, AC29, AC30, AC31, D27, D28: refused publications make no record and no call")
    void refusedPublications() {
        publish("svc-1", "1.0").isProblem(409, "notOnboarded");
        onboardingIn("APPROVED");
        publish("svc-1", "1.0").isProblem(409, "notOnboarded");
        String body = "{\"aiServiceId\":\"svc-1\",\"aiServiceVersion\":\"1.0\",\"description\":" + DESCRIPTION + "}";
        call("fm1", "POST", "/offerings", body).isProblem(403, "forbidden");
        call(null, "POST", "/offerings", body).isProblem(401, "unauthorized");
        call("publisher1", "POST", "/offerings", body.replace("\"aiServiceId\":\"svc-1\",", ""))
                .names("aiServiceId");
        publish("a".repeat(201), "1.0").names("aiServiceId");
        publish("a b", "1.0").names("aiServiceId");
        publish("svc-1", "").names("aiServiceVersion");
        publish("svc-1", "1".repeat(51)).names("aiServiceVersion");
        call("publisher1", "POST", "/offerings", body.replace(DESCRIPTION, "[]"))
                .names("description");
        call("publisher1", "POST", "/offerings", body.replace(DESCRIPTION, big(101, 1)))
                .names("description");
        call("publisher1", "POST", "/offerings", body.replace(DESCRIPTION, big(1, 65_600)))
                .names("description");
        call("publisher1", "GET", "/offerings/a%20b", null).names("aiServiceId");
        offering("svc-1").isProblem(404, "notFound");
        assertThat(creates()).isZero();
    }

    private static String big(int properties, int length) {
        return repeat(properties, i -> "\"p" + i + "\":\"" + "x".repeat(length) + "\"")
                .replace('[', '{')
                .replace(']', '}');
    }

    @Test
    @DisplayName("DOME-15/AC4: 503 to every try gives FAILED after 4 tries")
    void publishGivesUp() {
        connected();
        fault("create", 4, DOWN);
        publish("svc-1", "1.0").is(202);
        Answer failed = awaitOffering("svc-1", "FAILED");
        assertThat(failed.text("attempts")).isEqualTo("4");
        assertThat(failed.text("failureReason")).isNotBlank();
        assertThat(failed.text("domeOfferingId")).isNull();
        assertThat(creates()).isEqualTo(4);
        await(() -> audit().contains("publisher1 publishOffering svc-1 failure"), BridgeTest::audit);
    }

    @ParameterizedTest
    @CsvSource({"400,category missing,category missing", "422,no price,no price", "401,who are you,credentials"})
    @DisplayName("DOME-15/AC8, AC25, AC27: a rejection is recorded with its reason and not tried again")
    void publishRejected(int status, String reason, String expected) {
        connected();
        fault("create", 1, "\"status\":" + status + ",\"reason\":\"" + reason + "\"");
        publish("svc-1", "1.0").is(202);
        Answer failed = awaitOffering("svc-1", "FAILED");
        assertThat(failed.text("failureReason")).contains(expected);
        assertThat(failed.text("attempts")).isEqualTo("1");
        assertThat(creates()).isEqualTo(1);
    }

    @Test
    @DisplayName("DOME-15/AC27, AC28: refused, missing or unusable credentials are named and not tried again")
    void publishWithoutCredentials() {
        connected();
        fault("token", 1, "\"status\":401");
        publish("svc-1", "1.0").is(202);
        assertThat(awaitOffering("svc-1", "FAILED").text("failureReason")).contains("credentials");
        deleteSecret("credentials");
        DOME.resetRequests();
        publish("svc-1", "1.0").is(202);
        Answer failed = awaitOffering("svc-1", "FAILED");
        assertThat(failed.text("failureReason")).contains("credentials").contains("missing");
        assertThat(failed.text("attempts")).isEqualTo("1");
        secret("credentials", "{\"clientId\":\"x\"}");
        publish("svc-1", "1.0").is(202);
        await(() -> audit().stream().filter(e -> e.endsWith("failure")).count() == 3, BridgeTest::audit);
        assertThat(DOME.getAllServeEvents()).isEmpty();
    }

    @Test
    @DisplayName("DOME-15/AC10, AC17, AC24: a new attempt after FAILED, also with a new version, also after a 429")
    void publishAfterFailed() {
        connected();
        failed("svc-1");
        fault("create", 1, "\"status\":429");
        Answer again = publish("svc-1", "1.1").is(202);
        assertThat(again.text("state")).isEqualTo("PUBLISHING");
        assertThat(again.text("aiServiceVersion")).isEqualTo("1.1");
        assertThat(again.text("failureReason")).isNull();
        assertThat(awaitOffering("svc-1", "PUBLISHED").text("attempts")).isEqualTo("2");
        failed("svc-2");
        publish("svc-2", "1.0").is(202);
        awaitOffering("svc-2", "PUBLISHED");
    }

    @Test
    @DisplayName("DOME-15/AC11, AC19: after a withdrawal a new DOME offering is made and the old one stays retired")
    void publishAfterWithdrawn() {
        connected();
        published("svc-1");
        withdraw("svc-1").is(202);
        awaitOffering("svc-1", "WITHDRAWN");
        publish("svc-1", "1.1").is(202);
        awaitOffering("svc-1", "PUBLISHED");
        assertThat(held("svc-1")).hasSize(2);
        assertThat(status("svc-1", 0)).isEqualTo("retired");
        assertThat(status("svc-1", 1)).isEqualTo("Active");
    }

    @ParameterizedTest
    @CsvSource({"1.0", "1.1"})
    @DisplayName("DOME-15/AC12, AC18, DOME-16/AC9: a FAILED record that is live in DOME is patched, not created again")
    void publishLiveAgain(String version) {
        connected();
        String id = published("svc-1").text("domeOfferingId");
        fault("patch", 1, "\"status\":400,\"reason\":\"no good\"");
        align("svc-1", "1.1").is(202);
        Answer failed = awaitOffering("svc-1", "FAILED");
        assertThat(failed.text("failureReason")).contains("no good");
        assertThat(failed.text("attempts")).isEqualTo("1");
        assertThat(failed.text("domeOfferingId")).isEqualTo(id);

        publish("svc-1", version).is(202);
        assertThat(awaitOffering("svc-1", "PUBLISHED").text("domeOfferingId")).isEqualTo(id);
        assertThat(creates()).isEqualTo(1);
        assertThat(held("svc-1").getFirst().path("version").stringValue()).isEqualTo(version);
    }

    @Test
    @DisplayName("DOME-15/AC16, AC20, D16: a create whose answer was lost is found again, not repeated")
    void lostAnswer() {
        connected();
        published("svc-1");
        withdraw("svc-1").is(202);
        awaitOffering("svc-1", "WITHDRAWN");
        DOME.resetRequests();
        fault("create", 1, TIMEOUT);
        publish("svc-1", "1.0").is(202);
        Answer done = awaitOffering("svc-1", "PUBLISHED");
        assertThat(done.text("attempts")).isEqualTo("2");
        assertThat(creates()).isEqualTo(1);
        assertThat(patches()).isZero();
        assertThat(lookUps()).hasSize(1);
        assertThat(lookUps().getFirst().queryParameter("simplExternalReference").firstValue())
                .isEqualTo("energy-ds:svc-1");
        assertThat(held("svc-1")).hasSize(2);
        assertThat(done.text("domeOfferingId"))
                .isEqualTo(held("svc-1").getLast().path("id").stringValue());
    }

    @Test
    @DisplayName("D15, D16: of several found offerings the live one that changed last is taken")
    void severalFound() {
        connected();
        String found = "{'id':'%s','name':'n','lifecycleStatus':'%s','lastUpdate':'%s',"
                + "'simplExternalReference':'energy-ds:svc-1'}";
        String items = String.join(
                ",",
                found.formatted("po-old", "active", "2026-01-01T00:00:00Z"),
                found.formatted("po-new", "active", "2026-01-03T00:00:00Z"),
                found.formatted("po-older", "active", "2026-01-02T00:00:00Z"),
                found.formatted("po-retired", "Retired", "2026-01-04T00:00:00Z"));
        fault("create", 1, DOWN);
        fault("lookup", 1, "\"body\":\"[" + items.replace("'", "\\\"") + "]\"");
        publish("svc-1", "1.0").is(202);
        assertThat(awaitOffering("svc-1", "PUBLISHED").text("domeOfferingId")).isEqualTo("po-new");
        assertThat(LOGS)
                .anyMatch(e -> "WARN".equals(e.getLevel().toString())
                        && e.getFormattedMessage().contains("svc-1")
                        && e.getLoggerName().endsWith("Tmf620Catalogue"));
        assertThat(creates()).isEqualTo(1);
    }

    @Test
    @DisplayName("DOME-15/AC26: the last create timed out but is found: FAILED with its id")
    void lastAnswerLost() {
        connected();
        fault("create", 3, DOWN);
        fault("create", 1, TIMEOUT);
        publish("svc-1", "1.0").is(202);
        Answer failed = awaitOffering("svc-1", "FAILED");
        assertThat(failed.text("domeOfferingId")).isNotNull();
        assertThat(failed.text("attempts")).isEqualTo("4");
        assertThat(creates()).isEqualTo(4);
    }

    @Test
    @DisplayName("DOME-15/AC33: when the last look-up keeps failing the record is FAILED without an id")
    void lastLookUpFails() {
        connected();
        fault("create", 4, "\"delayMs\":700,\"status\":503");
        fault("lookup", 3, "\"body\":\"[]\"");
        fault("lookup", 4, DOWN);
        publish("svc-1", "1.0").is(202);
        Answer failed = awaitOffering("svc-1", "FAILED");
        assertThat(failed.text("domeOfferingId")).isNull();
        assertThat(failed.text("failureReason")).isNotBlank();
        assertThat(creates()).isEqualTo(4);
        assertThat(lookUps()).hasSize(7);
    }

    @Test
    @DisplayName("D10: a failure reason has the status code and exactly the first 500 characters of DOME's reason")
    void longReason() {
        connected();
        fault("create", 1, "\"status\":422,\"body\":\"{\\\"reason\\\":\\\"" + "x".repeat(600) + "\\\"}\"");
        publish("svc-1", "1.0").is(202);
        assertThat(awaitOffering("svc-1", "FAILED").text("failureReason"))
                .contains("422")
                .contains("x".repeat(500))
                .doesNotContain("x".repeat(501));
    }

    @Test
    @DisplayName("DOME-15/AC21, AC23, DOME-17/AC4: while PUBLISHING the same request is answered, others are refused")
    void whilePublishing() {
        connected();
        fault("create", 1, "\"delayMs\":300");
        publish("svc-1", "1.0").is(202);
        assertThat(publish("svc-1", "1.0").is(200).text("state")).isEqualTo("PUBLISHING");
        publish("svc-1", "1.1").isProblem(409, "invalidState");
        withdraw("svc-1").isProblem(409, "invalidState");
        awaitOffering("svc-1", "PUBLISHED");
        assertThat(held("svc-1")).hasSize(1);
    }

    @Test
    @DisplayName("DOME-15/AC22: two simultaneous requests give one 202, one 200 and one DOME offering")
    void simultaneousPublications() {
        connected();
        for (int round = 0; round < 5; round++) {
            String service = "svc-" + round;
            CompletableFuture<Integer> first =
                    CompletableFuture.supplyAsync(() -> publish(service, "1.0").status());
            CompletableFuture<Integer> second =
                    CompletableFuture.supplyAsync(() -> publish(service, "1.0").status());
            assertThat(List.of(first.join(), second.join())).containsExactlyInAnyOrder(200, 202);
            awaitOffering(service, "PUBLISHED");
            assertThat(held(service)).hasSize(1);
        }
    }

    // ---- DOME-16: align

    @Test
    @DisplayName("DOME-16/AC1, AC4, AC5, DOME-17/AC8: aligned in place, with a retry; refused while ALIGNING")
    void align() {
        connected();
        String id = published("svc-1").text("domeOfferingId");
        fault("patch", 1, "\"delayMs\":300,\"status\":503");
        assertThat(align("svc-1", "1.1").is(202).text("state")).isEqualTo("ALIGNING");
        align("svc-1", "1.1").isProblem(409, "invalidState");
        withdraw("svc-1").isProblem(409, "invalidState");

        Answer done = awaitOffering("svc-1", "PUBLISHED");
        assertThat(done.text("aiServiceVersion")).isEqualTo("1.1");
        assertThat(done.text("attempts")).isEqualTo("2");
        assertThat(done.text("domeOfferingId")).isEqualTo(id);
        assertThat(held("svc-1").getFirst().path("description").stringValue()).isEqualTo("Newer");
        assertThat(creates()).isEqualTo(1);
        assertThat(domeRequests("PATCH", RECORD))
                .noneMatch(patch -> patch.getBodyAsString().contains("lifecycleStatus"));
    }

    @Test
    @DisplayName("DOME-16/AC2, AC3, AC13, AC15: refused changes")
    void refusedChanges() {
        align("svc-9", "1.1").isProblem(404, "notFound");
        connected();
        published("svc-1");
        call("fm1", "PUT", "/offerings/svc-1", "{\"aiServiceVersion\":\"1.1\",\"description\":" + DESCRIPTION + "}")
                .isProblem(403, "forbidden");
        call("publisher1", "PUT", "/offerings/svc-1", "{\"aiServiceVersion\":\"1.1\"}")
                .names("description");
        assertThat(offering("svc-1").text("aiServiceVersion")).isEqualTo("1.0");
        withdraw("svc-1").is(202);
        awaitOffering("svc-1", "WITHDRAWN");
        align("svc-1", "1.1").isProblem(409, "invalidState");
    }

    @Test
    @DisplayName("DOME-16/AC10, AC11, AC12, D17: a failed change keeps the DOME offering")
    void failedChanges() {
        connected();
        String id = published("svc-1").text("domeOfferingId");
        fault("patch", 4, DOWN);
        align("svc-1", "1.1").is(202);
        assertThat(awaitOffering("svc-1", "FAILED").text("attempts")).isEqualTo("4");
        assertThat(offering("svc-1").text("domeOfferingId")).isEqualTo(id);

        published("svc-2");
        fault("token", 1, "\"status\":403");
        align("svc-2", "1.1").is(202);
        Answer refused = awaitOffering("svc-2", "FAILED");
        assertThat(refused.text("failureReason")).contains("credentials");
        assertThat(refused.text("attempts")).isEqualTo("1");

        published("svc-3");
        fault("patch", 1, "\"status\":404");
        align("svc-3", "1.1").is(202);
        assertThat(awaitOffering("svc-3", "FAILED").text("failureReason")).isEqualTo("offering unknown in DOME (404)");

        published("svc-4");
        deleteSecret("credentials");
        DOME.resetRequests();
        align("svc-4", "1.1").is(202);
        assertThat(awaitOffering("svc-4", "FAILED").text("failureReason")).contains("credentials");
        withdraw("svc-4").is(202);
        assertThat(awaitOffering("svc-4", "FAILED").text("attempts")).isEqualTo("1");
        assertThat(DOME.getAllServeEvents()).isEmpty();
    }

    // ---- DOME-17: withdraw

    @Test
    @DisplayName("DOME-17/AC1, AC2, AC3, AC14: retired in DOME, WITHDRAWN in the Bridge")
    void withdrawPublished() {
        withdraw("svc-9").isProblem(404, "notFound");
        connected();
        published("svc-1");
        call("fm1", "DELETE", "/offerings/svc-1", null).isProblem(403, "forbidden");
        assertThat(withdraw("svc-1").is(202).text("state")).isEqualTo("WITHDRAWING");
        awaitOffering("svc-1", "WITHDRAWN");
        assertThat(status("svc-1", 0)).isEqualTo("retired");
        withdraw("svc-1").isProblem(409, "invalidState");
    }

    @Test
    @DisplayName("DOME-17/AC5, AC11: a record without an id is looked up once, and retired when found")
    void withdrawWithoutId() {
        connected();
        failed("svc-1");
        withdraw("svc-1").is(202);
        awaitOffering("svc-1", "WITHDRAWN");
        assertThat(lookUps()).hasSize(1);
        assertThat(patches()).isZero();

        failed("svc-2");
        seedDome("{\"id\":\"po-lost\",\"name\":\"x\",\"lifecycleStatus\":\"Active\","
                + "\"simplExternalReference\":\"energy-ds:svc-2\"}");
        withdraw("svc-2").is(202);
        awaitOffering("svc-2", "WITHDRAWN");
        assertThat(status("svc-2", 0)).isEqualTo("retired");
    }

    @Test
    @DisplayName("DOME-17/AC6, AC7, AC10, AC12: a failed withdrawal keeps the id and can be ordered again")
    void failedWithdrawal() {
        connected();
        String id = published("svc-1").text("domeOfferingId");
        fault("patch", 1, "\"status\":400,\"reason\":\"not allowed\"");
        withdraw("svc-1").is(202);
        Answer rejected = awaitOffering("svc-1", "FAILED");
        assertThat(rejected.text("failureReason")).contains("not allowed");
        assertThat(rejected.text("attempts")).isEqualTo("1");
        fault("patch", 4, DOWN);
        withdraw("svc-1").is(202);
        await(
                () -> "4".equals(offering("svc-1").text("attempts")),
                () -> offering("svc-1").body());
        assertThat(awaitOffering("svc-1", "FAILED").text("domeOfferingId")).isEqualTo(id);
        fault("token", 1, "\"status\":401");
        withdraw("svc-1").is(202);
        assertThat(awaitOffering("svc-1", "FAILED").text("failureReason")).contains("credentials");
        withdraw("svc-1").is(202);
        awaitOffering("svc-1", "WITHDRAWN");
        assertThat(status("svc-1", 0)).isEqualTo("retired");
    }

    @Test
    @DisplayName("DOME-17/AC13: a withdrawal without readable credentials fails at once, without a call to DOME")
    void withdrawWithoutCredentials() {
        connected();
        published("svc-1");
        deleteSecret("credentials");
        DOME.resetRequests();
        withdraw("svc-1").is(202);
        Answer failed = awaitOffering("svc-1", "FAILED");
        assertThat(failed.text("failureReason")).contains("credentials");
        assertThat(failed.text("attempts")).isEqualTo("1");
        assertThat(DOME.getAllServeEvents()).isEmpty();
    }

    @Test
    @DisplayName("DOME-17/AC15: a look-up that keeps failing never gives WITHDRAWN")
    void withdrawLookUpFails() {
        connected();
        failed("svc-1");
        fault("lookup", 4, DOWN);
        withdraw("svc-1").is(202);
        Answer failed = awaitOffering("svc-1", "FAILED");
        assertThat(failed.text("failureReason")).isNotBlank();
        assertThat(failed.text("domeOfferingId")).isNull();
        assertThat(patches()).isZero();
        assertThat(lookUps()).hasSize(4);
    }

    @Test
    @DisplayName("D21: a record that is being withdrawn takes no second DELETE and no PUT")
    void whileWithdrawing() {
        connected();
        published("svc-1");
        fault("patch", 1, "\"delayMs\":300");
        withdraw("svc-1").is(202);
        withdraw("svc-1").isProblem(409, "invalidState");
        align("svc-1", "1.1").isProblem(409, "invalidState");
        awaitOffering("svc-1", "WITHDRAWN");
    }

    @Test
    @DisplayName("DOME-17/AC16, D41: DOME no longer knows the offering: WITHDRAWN without a retry")
    void withdrawUnknown() {
        connected();
        published("svc-1");
        fault("patch", 1, "\"status\":404");
        withdraw("svc-1").is(202);
        Answer done = awaitOffering("svc-1", "WITHDRAWN");
        assertThat(done.text("failureReason")).isNull();
        assertThat(patches()).isEqualTo(1);
    }
}
