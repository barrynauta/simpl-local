package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.domebridge.application.WorkRunner;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The store or a replica fails in the middle of the work, and the backlog is full of failing items. */
class FailureTest extends BridgeTest {

    @Autowired
    private WorkRunner runner;

    @AfterEach
    void repairStore() {
        jdbc.sql("DROP TRIGGER IF EXISTS broken ON offering").update();
        jdbc.sql("DROP TRIGGER IF EXISTS broken ON work_item").update();
        jdbc.sql("DROP TRIGGER IF EXISTS broken ON onboarding").update();
    }

    private void breakStore(String when) {
        jdbc.sql("CREATE OR REPLACE FUNCTION fail() RETURNS trigger LANGUAGE plpgsql AS"
                        + " 'BEGIN RAISE EXCEPTION ''broken by a test''; END'")
                .update();
        jdbc.sql("CREATE TRIGGER broken BEFORE " + when + " FOR EACH ROW EXECUTE FUNCTION fail()")
                .update();
    }

    @Test
    @DisplayName("AD-07: a record is never stored without its work item")
    void publishIsOneTransaction() {
        connected();
        breakStore("INSERT ON work_item");
        publish("svc-1", "1.0").isProblem(500, "internalError");
        offering("svc-1").isProblem(404, "notFound");
        deactivate().isProblem(500, "internalError");
        assertThat(onboarding().text("state")).isEqualTo("CONNECTED");
        repairStore();
        published("svc-1");
    }

    @Test
    @DisplayName(
            "DOME-15/AC15, AC16: the store fails after the create; the work goes on after the lease, without a second offering")
    void storeFailsAfterCreate() {
        connected();
        jdbc.sql("CREATE OR REPLACE FUNCTION fail() RETURNS trigger LANGUAGE plpgsql AS"
                        + " 'BEGIN IF NEW.state = ''PUBLISHED'' THEN RAISE EXCEPTION ''broken by a test''; END IF;"
                        + " RETURN NEW; END'")
                .update();
        jdbc.sql("CREATE TRIGGER broken BEFORE UPDATE ON offering FOR EACH ROW EXECUTE FUNCTION fail()")
                .update();
        publish("svc-1", "1.0").is(202);
        await(() -> held("svc-1").size() == 1, () -> held("svc-1"));
        assertThat(offering("svc-1").text("state")).isEqualTo("PUBLISHING");
        repairStore();
        Answer done = awaitOffering("svc-1", "PUBLISHED");
        assertThat(done.text("domeOfferingId"))
                .isEqualTo(held("svc-1").getFirst().path("id").stringValue());
        assertThat(held("svc-1")).hasSize(1);
        assertThat(domeCalls("POST", OFFERINGS)).isEqualTo(1);
    }

    @Test
    @DisplayName("DOME-16/AC8, DOME-17/AC9, D19: work of a replica that stopped is taken over after its lease")
    void takeover() {
        connected();
        published("svc-1");
        published("svc-2");
        for (String[] work : new String[][] {{"svc-1", "ALIGNING", "ALIGN"}, {"svc-2", "WITHDRAWING", "WITHDRAW"}}) {
            jdbc.sql("UPDATE offering SET state = ? WHERE ai_service_id = ?")
                    .params(work[1], work[0])
                    .update();
            stoppedReplica(work[2], work[0]);
        }
        runner.runDueItems();
        assertThat(offering("svc-1").text("state")).isEqualTo("ALIGNING");
        assertThat(awaitOffering("svc-1", "PUBLISHED").text("attempts")).isEqualTo("1");
        awaitOffering("svc-2", "WITHDRAWN");

        jdbc.sql("UPDATE onboarding SET state = 'DEACTIVATING'").update();
        stoppedReplica("DEACTIVATE", null);
        awaitOnboarding("DEACTIVATED");
        assertThat(offering("svc-1").text("state")).isEqualTo("WITHDRAWN");
    }

    private void stoppedReplica(String kind, String service) {
        jdbc.sql("INSERT INTO work_item (kind, ai_service_id, payload, attempts, requested_by, correlation_id,"
                        + " next_attempt_at, lease_owner, lease_until, created_at) VALUES (?, ?, ?, 1, 'publisher1',"
                        + " '0af7651916cd43dd8448eb211c80319c', now(), 'stopped', now() + interval '1 second', now())")
                .params(kind, service, "{\"name\":\"taken over\"}")
                .update();
    }

    @Test
    @DisplayName("AD-07: more failing items than workers do not keep others from their turn")
    void fairBacklog() {
        connected();
        List<String> failing = new ArrayList<>();
        fault("create", 60, "\"status\":429");
        for (int i = 0; i < 20; i++) {
            failing.add("bad-" + i);
            publish("bad-" + i, "1.0").is(202);
        }
        await(() -> domeCalls("POST", OFFERINGS) >= 20, () -> domeCalls("POST", OFFERINGS));
        published("svc-2");
        published("svc-3");
        for (String service : failing) {
            awaitOffering(service, "PUBLISHED");
        }
    }

    @Test
    @DisplayName("API-X05: an open circuit costs a work item no try")
    void openCircuit() {
        connected("notoken");
        fault("create", 5, "\"status\":503");
        publish("svc-1", "1.0").is(202);
        awaitOffering("svc-1", "FAILED");
        publish("svc-2", "1.0").is(202);
        Answer done = awaitOffering("svc-2", "PUBLISHED");
        assertThat(done.text("attempts")).isEqualTo("2");
        assertThat(domeCalls("POST", OFFERINGS)).isEqualTo(6);
    }

    @Test
    @DisplayName("DOME-14/AC10: a secret that cannot be deleted must be removed by hand")
    void secretCannotBeDeleted() {
        secret("protected-credentials", "{\"clientId\":\"a\",\"clientSecret\":\"b\"}");
        onboardingIn("APPROVED");
        connectWith("protected-credentials").is(200);
        deactivate().is(202);
        Answer done = awaitOnboarding("DEACTIVATED");
        assertThat(done.text("secretRemovalRequired")).isEqualTo("true");
        assertThat(secretExists("protected-credentials")).isTrue();
        assertThat(LOGS).anyMatch(e -> e.getFormattedMessage().contains("must be removed by hand"));
        assertThat(fm("POST", "/onboarding", REQUEST.formatted("sandbox"))
                        .is(201)
                        .text("secretRemovalRequired"))
                .isEqualTo("true");
    }
}
