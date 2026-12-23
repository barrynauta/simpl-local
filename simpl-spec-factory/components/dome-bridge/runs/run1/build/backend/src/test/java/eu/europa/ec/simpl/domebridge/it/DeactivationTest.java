package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeactivationTest extends BridgeTest {

    private static final String RECORD = OFFERINGS + "/.+";

    @Test
    @DisplayName("DOME-14/AC1, AC4, AC6, DOME-15/AC29: ends, removes the secret and stops publishing")
    void withoutOfferings() {
        connected();
        LOGS.clear();
        Answer accepted = deactivate().is(202);
        assertThat(accepted.text("state")).isEqualTo("DEACTIVATING");
        assertThat(accepted.http().headers().firstValue("Location")).hasValue("/domeBridge/v1/onboarding");
        Answer done = awaitOnboarding("DEACTIVATED");
        assertThat(done.text("secretRemovalRequired")).isEqualTo("false");
        assertThat(secretExists("credentials")).isFalse();
        await(() -> audit().size() == 2, BridgeTest::audit);
        assertThat(audit())
                .containsExactly(
                        "fm1 deactivateOnboarding onboarding accepted", "fm1 deactivateOnboarding onboarding success");
        deactivate().isProblem(409, "invalidState");
        publish("svc-1", "1.0").isProblem(409, "notOnboarded");
    }

    @Test
    @DisplayName("DOME-14, D20: an APPROVED onboarding has no secret to remove")
    void approved() {
        onboardingIn("APPROVED");
        deactivate().is(202);
        awaitOnboarding("DEACTIVATED");
        assertThat(secretExists("credentials")).isTrue();
    }

    @Test
    @DisplayName("DOME-14/AC2, AC9: every live offering is withdrawn first, a FAILED one with an id too")
    void withOfferings() {
        connected();
        published("svc-1");
        published("svc-2");
        fault("patch", 1, "\"status\":400");
        align("svc-2", "1.1").is(202);
        awaitOffering("svc-2", "FAILED");
        deactivate().is(202);
        awaitOnboarding("DEACTIVATED");
        for (String service : new String[] {"svc-1", "svc-2"}) {
            assertThat(offering(service).text("state")).isEqualTo("WITHDRAWN");
            assertThat(held(service).getFirst().path("lifecycleStatus").stringValue())
                    .isEqualTo("retired");
        }
    }

    @Test
    @DisplayName("DOME-14/AC3, AC16: what cannot be withdrawn is reported; a second try can succeed")
    void remaining() {
        connected();
        published("svc-1");
        fault("patch", 1, "\"status\":400,\"reason\":\"not allowed\"");
        LOGS.clear();
        deactivate().is(202);
        Answer stopped = awaitOnboarding("CONNECTED");
        assertThat(stopped.text("deactivationFailure.type"))
                .isEqualTo("urn:problem-type:simpl:domeBridge:offeringsStillPublished");
        assertThat(stopped.text("deactivationFailure.remainingOfferings.0")).isEqualTo("svc-1");
        assertThat(offering("svc-1").text("state")).isEqualTo("FAILED");
        assertThat(offering("svc-1").text("domeOfferingId")).isNotNull();
        assertThat(secretExists("credentials")).isTrue();
        await(() -> audit().contains("fm1 deactivateOnboarding onboarding failure"), BridgeTest::audit);

        assertThat(deactivate().is(202).body().has("deactivationFailure")).isFalse();
        awaitOnboarding("DEACTIVATED");
        assertThat(offering("svc-1").text("state")).isEqualTo("WITHDRAWN");
    }

    @Test
    @DisplayName("D41: a 404 on a retire does not stop a deactivation")
    void unknownInDome() {
        connected();
        published("svc-1");
        published("svc-2");
        fault("patch", 1, "\"status\":404");
        deactivate().is(202);
        assertThat(awaitOnboarding("DEACTIVATED").body().has("deactivationFailure"))
                .isFalse();
        assertThat(offering("svc-1").text("state")).isEqualTo("WITHDRAWN");
        assertThat(offering("svc-2").text("state")).isEqualTo("WITHDRAWN");
    }

    @Test
    @DisplayName("D21: a DELETE while deactivating follows the state of the record")
    void deleteWhileDeactivating() {
        connected();
        published("svc-1");
        published("svc-2");
        fault("patch", 1, "\"status\":400");
        align("svc-2", "1.1").is(202);
        assertThat(awaitOffering("svc-2", "FAILED").text("domeOfferingId")).isNotNull();
        fault("create", 1, "\"delayMs\":350");
        publish("svc-3", "1.0").is(202);
        deactivate().is(202);
        assertThat(withdraw("svc-1").is(202).text("state")).isEqualTo("WITHDRAWING");
        assertThat(withdraw("svc-2").is(202).text("state")).isEqualTo("WITHDRAWING");
        withdraw("svc-3").isProblem(409, "invalidState");
        awaitOnboarding("DEACTIVATED");
    }

    @Test
    @DisplayName("DOME-14/AC19: an offering that cannot be looked up remains")
    void lookUpFails() {
        connected();
        failed("svc-2");
        fault("lookup", 4, "\"status\":503");
        deactivate().is(202);
        Answer stopped = awaitOnboarding("CONNECTED");
        assertThat(stopped.text("deactivationFailure.remainingOfferings.0")).isEqualTo("svc-2");
        assertThat(offering("svc-2").text("failureReason")).isNotBlank();
        assertThat(secretExists("credentials")).isTrue();
    }

    @Test
    @DisplayName("DOME-14/AC7, AC8, AC12, DOME-16/AC7: waits for a publication and refuses new work meanwhile")
    void whilePublishing() {
        connected();
        published("svc-2");
        fault("create", 1, "\"delayMs\":350");
        publish("svc-1", "1.0").is(202);
        deactivate().is(202);
        deactivate().isProblem(409, "invalidState");
        publish("svc-3", "1.0").isProblem(409, "notOnboarded");
        align("svc-2", "1.1").isProblem(409, "invalidState");
        assertThat(domeCalls("PATCH", RECORD)).isZero();
        awaitOnboarding("DEACTIVATED");
        assertThat(held("svc-1").getFirst().path("lifecycleStatus").stringValue())
                .isEqualTo("retired");
    }

    @Test
    @DisplayName("DOME-14/AC13, AC14: waits for an alignment and does not repeat a withdrawal")
    void whileInWork() {
        connected();
        published("svc-1");
        published("svc-2");
        fault("patch", 2, "\"delayMs\":250");
        align("svc-1", "1.1").is(202);
        withdraw("svc-2").is(202);
        deactivate().is(202);
        awaitOnboarding("DEACTIVATED");
        String second = held("svc-2").getFirst().path("id").stringValue();
        assertThat(domeCalls("PATCH", OFFERINGS + "/" + second)).isEqualTo(1);
        assertThat(offering("svc-1").text("state")).isEqualTo("WITHDRAWN");
    }

    @Test
    @DisplayName("DOME-14/AC15: a publication that DOME rejects meanwhile needs no withdrawal in DOME")
    void rejectedMeanwhile() {
        connected();
        fault("create", 1, "\"delayMs\":300,\"status\":400");
        publish("svc-1", "1.0").is(202);
        deactivate().is(202);
        awaitOnboarding("DEACTIVATED");
        assertThat(offering("svc-1").text("state")).isEqualTo("WITHDRAWN");
        assertThat(offering("svc-1").text("domeOfferingId")).isNull();
        assertThat(domeCalls("PATCH", RECORD)).isZero();
    }

    @Test
    @DisplayName("DOME-14/AC5, AC11, AC17, AC18: refused deactivations")
    void refused() {
        String path = "/onboarding/deactivation";
        fm("POST", path, null, "\"1\"").isProblem(404, "notFound");
        connected();
        fm("POST", path, null, "\"2\"").isProblem(412, "versionMismatch");
        fm("POST", path, null).isProblem(428, "versionRequired");
        call("norole1", "POST", path, null, "If-Match", etag()).isProblem(403, "forbidden");
        assertThat(onboarding().text("state")).isEqualTo("CONNECTED");
    }
}
