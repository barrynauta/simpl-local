package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.manager.jobs.EstablishmentTimeoutJob;
import eu.simpl.contract.manager.store.TaskStore;
import java.sql.Timestamp;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The outbox worker, the establishment timeout job and a store failure in the middle of the run. */
class JobsAndStoreTest extends IntegrationBase {
    @Autowired
    EstablishmentTimeoutJob timeouts;

    @Autowired
    TaskStore tasks;

    @Test
    void everyTaskGetsATurnWhenMoreThanOneBatchKeepsFailing() {
        STUB.on("POST", "/connector/notifications/fail-.+", 400, "{}");
        Instant now = Instant.now();
        for (int i = 0; i < 40; i++) {
            tasks.enqueue(
                    "NOTIFY",
                    "fail-" + i,
                    "{\"type\":\"OFFER_CREATED\",\"contractNegotiationId\":\"fail-" + i
                            + "\",\"occurredAt\":\"2026-01-01T00:00:00Z\",\"payload\":{}}",
                    "c",
                    4,
                    now);
        }
        String ok = id();
        tasks.enqueue(
                "NOTIFY",
                ok,
                "{\"type\":\"OFFER_CREATED\",\"contractNegotiationId\":\"" + ok
                        + "\",\"occurredAt\":\"2026-01-01T00:00:00Z\",\"payload\":{}}",
                "c",
                4,
                now.plusMillis(1));
        awaitCalls("/connector/notifications/" + ok, 1);
        long end = System.currentTimeMillis() + 30000;
        while (System.currentTimeMillis() < end && tasks.pending() > 0) {
            sleep(200);
        }
        assertThat(STUB.calls("/connector/notifications/fail-.+").size()).isGreaterThanOrEqualTo(40);
        assertThat(jdbc.sql(
                                "SELECT count(*) FROM task WHERE status <> 'PENDING' AND contract_negotiation_id LIKE 'fail-%'")
                        .query(Long.class)
                        .single())
                .isEqualTo(40);
    }

    @Test
    void establishmentTimeoutPagesThroughMoreThanOnePage() {
        String marker = "to-" + id().substring(0, 8);
        Timestamp old = Timestamp.from(Instant.now().minusSeconds(7200));
        for (int i = 0; i < 130; i++) {
            String pn = marker + "-" + i;
            connector(
                    "POST",
                    "/agreements/" + pn + "/search",
                    "{\"consumerId\":\"" + OTHER + "\",\"assetId\":\"" + pn + "\"}");
        }
        jdbc.sql(
                        "UPDATE usage_contract SET created_date = :t, last_updated_date = :t WHERE contract_negotiation_id LIKE :m")
                .param("t", old)
                .param("m", marker + "-%")
                .update();
        timeouts.run();
        assertThat(STUB.calls("/connector/notifications/" + marker + "-.*").stream()
                        .filter(c -> c.body().contains("ESTABLISHMENT_TIMEOUT"))
                        .count())
                .isLessThanOrEqualTo(130);
        assertThat(jdbc.sql(
                                "SELECT count(*) FROM usage_contract WHERE contract_negotiation_id LIKE :m AND establishment_status = 'TERMINATED' AND lifecycle_status = 'TERMINATED'")
                        .param("m", marker + "-%")
                        .query(Long.class)
                        .single())
                .isEqualTo(130);
        assertThat(send("GET", "/actuator/prometheus", null).body())
                .containsPattern("contract_establishment_timeouts_total\\{[^}]*terminated");
    }

    @Test
    void storeFailureInTheMiddleOfARunAnswers500AndRecovers() {
        String[] p = providerCreated();
        var docker = POSTGRES.getDockerClient();
        docker.pauseContainerCmd(POSTGRES.getContainerId()).exec();
        try {
            Resp r = writer("GET", "/usageContracts/" + p[0], null);
            assertThat(r.status()).isEqualTo(500);
            assertThat(r.type()).isEqualTo("urn:problem-type:simpl:internalServerError");
            assertThat(r.body()).doesNotContain("SQL", "jdbc", "postgres");
            assertThat(connector("POST", "/agreements/" + id() + "/search", "{\"consumerId\":\"c\",\"assetId\":\"a\"}")
                            .status())
                    .isEqualTo(500);
            assertThat(send("GET", "/health", null).status()).isEqualTo(503);
            assertThat(send("GET", "/health/liveness", null).status()).isEqualTo(200);
        } finally {
            docker.unpauseContainerCmd(POSTGRES.getContainerId()).exec();
        }
        long end = System.currentTimeMillis() + 20000;
        int status = 0;
        while (System.currentTimeMillis() < end && status != 200) {
            status = writer("GET", "/usageContracts/" + p[0], null).status();
            sleep(300);
        }
        assertThat(status).isEqualTo(200);
    }

    @Test
    void theTraceOfTheRequestReachesTheConnectorNotification() {
        String pn = id();
        String trace = "4bf92f3577b34da6a3ce929d0e0e4736";
        Resp r = send(
                "POST",
                "/contract/v1/agreements/" + pn + "/search",
                "{\"consumerId\":\"" + OTHER + "\",\"assetId\":\"a\"}",
                "X-Api-Key",
                KEY,
                "Content-Type",
                "application/json",
                "X-Correlation-Id",
                "trace-it-1",
                "traceparent",
                "00-" + trace + "-00f067aa0ba902b7-01");
        assertThat(r.status()).isEqualTo(200);
        var call = awaitCalls("/connector/notifications/" + pn, 1).get(0);
        assertThat(call.header("X-Correlation-Id")).isEqualTo("trace-it-1");
        assertThat(call.header("traceparent")).startsWith("00-" + trace + "-");
    }

    @Test
    void failingSignedCallsDoNotStopNotificationRetries() {
        drained();
        // Open the request-path connector breaker with failing /signed calls.
        STUB.on("POST", "/connector/signed/.+/(true|false)", 503, "{}");
        for (int i = 0; i < 12; i++) {
            String[] c = consumerOffer();
            send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/reject", null, "X-Api-Key", UI_KEY);
        }
        STUB.on("POST", "/connector/notifications/.+", 503, "{}");
        String pn = id();
        connector("POST", "/agreements/" + pn + "/search", "{\"consumerId\":\"" + OTHER + "\",\"assetId\":\"a\"}");
        long end = System.currentTimeMillis() + 15000;
        while (System.currentTimeMillis() < end
                && STUB.calls("/connector/notifications/" + pn).size() < 2) {
            sleep(200);
        }
        assertThat(STUB.calls("/connector/notifications/" + pn).size()).isGreaterThanOrEqualTo(2);
        assertThat(details(pn).get("establishmentStatus").asString()).isEqualTo("INITIATED");
        stubsOk();
        drained();
    }

    @Test
    void aNotificationStoppedByAnOpenBreakerIsTriedLater() {
        drained();
        // Open the notification breaker with 10 failing one-shot tasks, then queue one more notification.
        STUB.on("POST", "/connector/notifications/.+", 503, "{}");
        Instant now = Instant.now();
        for (int i = 0; i < 10; i++) {
            tasks.enqueue("NOTIFY", "cb-" + i, "{\"type\":\"OFFER_CREATED\",\"payload\":{}}", "c", 1, now);
        }
        awaitCalls("/connector/notifications/cb-.+", 10);
        sleep(300);
        STUB.on("POST", "/connector/notifications/.+", 200, "{}");
        String pn = id();
        tasks.enqueue("NOTIFY", pn, "{\"type\":\"OFFER_CREATED\",\"payload\":{}}", "c", 1, Instant.now());
        // Its first claim meets the open breaker; that is no try, so its single attempt is still made later.
        awaitCalls("/connector/notifications/" + pn, 1);
        drained();
    }

    /** Waits until no task is pending, with every neighbour answering normally. */
    private void drained() {
        stubsOk();
        long end = System.currentTimeMillis() + 40000;
        while (System.currentTimeMillis() < end && tasks.pending() > 0) {
            sleep(200);
        }
        sleep(2500);
    }
}
