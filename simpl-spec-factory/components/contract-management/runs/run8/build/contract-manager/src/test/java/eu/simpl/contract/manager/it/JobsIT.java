package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.manager.service.EstablishmentTimeoutJob;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Scheduled jobs and the outbox (D13, D15, D41): whole backlog, retries, breaker. */
class JobsIT extends AbstractIT {

    @Autowired
    EstablishmentTimeoutJob timeoutJob;

    @Test
    void timeoutJobPagesThroughTheWholeBacklog() {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 230; i++) {
            String id = newId();
            jdbc.sql("insert into usage_contract (contract_negotiation_id, side, asset_id, provider_id, consumer_id,"
                            + " establishment_status, lifecycle_status, process_status, created_date, last_updated_date,"
                            + " version) values (:id, 'PROVIDER', 'a', :p, :c, 'INITIATED', 'PENDING', 'NONE',"
                            + " now() - interval '2 hours', now() - interval '2 hours', 0)")
                    .param("id", id)
                    .param("p", SELF)
                    .param("c", OTHER)
                    .update();
            ids.add(id);
        }
        String fresh = newId();
        jdbc.sql(
                        "insert into usage_contract (contract_negotiation_id, side, asset_id, provider_id, consumer_id,"
                                + " establishment_status, lifecycle_status, process_status, created_date, last_updated_date,"
                                + " version) values (:id, 'PROVIDER', 'a', :p, :c, 'INITIATED', 'PENDING', 'NONE', now(), now(), 0)")
                .param("id", fresh)
                .param("p", SELF)
                .param("c", OTHER)
                .update();
        timeoutJob.runRound();
        for (String id : ids) {
            assertThat(establishment(id)).isEqualTo("TERMINATED");
        }
        assertThat(column(ids.getFirst(), "rejection_reason")).isEqualTo("ESTABLISHMENT_TIMEOUT");
        assertThat(establishment(fresh)).isEqualTo("INITIATED");
        await("timeout notifications", () -> stubs.calls("connector").size() >= 230);
        timeoutJob.scheduled();
    }

    @Test
    void notificationsAreRetriedUntilTheConnectorAnswers() {
        String id = newId();
        jdbc.sql("insert into usage_contract (contract_negotiation_id, side, asset_id, provider_id, consumer_id,"
                        + " establishment_status, lifecycle_status, process_status, created_date, last_updated_date,"
                        + " version) values (:id, 'PROVIDER', 'a', :p, :c, 'CREATED', 'PENDING', 'NONE',"
                        + " now() - interval '2 hours', now() - interval '2 hours', 0)")
                .param("id", id)
                .param("p", SELF)
                .param("c", OTHER)
                .update();
        stubs.mode("connector", "FAIL_500");
        timeoutJob.runRound();
        assertThat(establishment(id)).isEqualTo("TERMINATED");
        await("first attempt", () -> !stubs.calls("connector", "POST", "/connector/notifications/" + id)
                .isEmpty());
        stubs.mode("connector", "OK");
        await(
                "delivered",
                () -> jdbc.sql("select count(*) from background_task where contract_negotiation_id = :id")
                                .param("id", id)
                                .query(Long.class)
                                .single()
                        == 0);
        assertThat(stubs.calls("connector", "POST", "/connector/notifications/" + id)
                        .size())
                .isGreaterThan(1);
    }

    @Test
    void rejectAnswersAServerErrorWhenTheConnectorIsDown() {
        stubs.mode("connector", "FAIL_500");
        String consumer = consumerOffer(UUID.randomUUID(), "asset-" + UUID.randomUUID());
        assertThat(decide(consumer, "reject").status()).isEqualTo(500);
        stubs.mode("connector", "OK");
        assertThat(decide(consumer, "reject").status()).isEqualTo(200);
    }

    @Test
    void slowNeighbourTimesOut() {
        String consumer = consumerOffer(UUID.randomUUID(), "asset-" + UUID.randomUUID());
        stubs.mode("vc-issuer", "TIMEOUT");
        long start = System.nanoTime();
        Http.Response r = decide(consumer, "accept");
        long millis = (System.nanoTime() - start) / 1_000_000;
        stubs.mode("vc-issuer", "OK");
        assertThat(r.status()).isEqualTo(500);
        assertThat(millis).isLessThan(3000);
    }

    @Test
    void breakerOpensAfterRepeatedFailures() {
        stubs.mode("contract-ui", "FAIL_500");
        Http.Response last = null;
        for (int i = 0; i < 12; i++) {
            last = http.post(BASE + "/contractOffers/" + newId())
                    .key(CONNECTOR)
                    .json(offerBody(UUID.randomUUID(), "a", html("o")))
                    .send();
        }
        assertThat(last.status()).isEqualTo(500);
        assertThat(last.field("detail")).contains("unavailable");
        int before = stubs.calls("contract-ui").size();
        http.post(BASE + "/contractOffers/" + newId())
                .key(CONNECTOR)
                .json(offerBody(UUID.randomUUID(), "a", html("o")))
                .send();
        assertThat(stubs.calls("contract-ui").size()).isEqualTo(before);
        stubs.mode("contract-ui", "OK");
        await(
                "breaker closes",
                () -> http.post(BASE + "/contractOffers/" + newId())
                                .key(CONNECTOR)
                                .json(offerBody(UUID.randomUUID(), "a", html("o")))
                                .send()
                                .status()
                        == 200);
    }
}
