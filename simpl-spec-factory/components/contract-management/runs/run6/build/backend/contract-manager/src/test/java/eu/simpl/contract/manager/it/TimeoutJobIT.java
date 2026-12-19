package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.service.EstablishmentTimeoutJob;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** The establishment timeout job pages the whole backlog and a failing item does not block the others. */
class TimeoutJobIT extends CmIntegrationTest {

    @Autowired
    EstablishmentTimeoutJob job;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void everyStaleItemGetsATurnAndAFailureStaysLocal() throws Exception {
        List<String> stale = new ArrayList<>();
        for (int i = 0; i < 230; i++) {
            String n = id("t" + i);
            providerCreated(n, CONSUMER, "a");
            stale.add(n);
        }
        String fresh = id("fresh");
        providerCreated(fresh, CONSUMER, "a");
        String finalized = id("fin");
        providerCreated(finalized, CONSUMER, "a");
        jdbc.update(
                "UPDATE usage_contract SET establishment_status = 'FINALIZED' WHERE contract_negotiation_id = ?",
                finalized);
        jdbc.update(
                "UPDATE usage_contract SET last_updated_date = now() - interval '2 hours'"
                        + " WHERE contract_negotiation_id LIKE 't%' OR contract_negotiation_id = ?",
                finalized);
        String broken = stale.get(0);
        jdbc.execute("CREATE OR REPLACE FUNCTION refuse_update() RETURNS trigger AS $$ BEGIN"
                + " IF OLD.contract_negotiation_id = '" + broken + "' THEN RAISE EXCEPTION 'refused'; END IF;"
                + " RETURN NEW; END $$ LANGUAGE plpgsql");
        jdbc.execute("CREATE TRIGGER refuse_update BEFORE UPDATE ON usage_contract FOR EACH ROW"
                + " EXECUTE FUNCTION refuse_update()");
        try {
            int ended = job.runOnce();
            assertThat(ended).isGreaterThanOrEqualTo(229);
        } finally {
            jdbc.execute("DROP TRIGGER refuse_update ON usage_contract");
        }
        for (String n : stale.subList(1, stale.size())) {
            var c = repository.find(n).orElseThrow();
            assertThat(c.getEstablishmentStatus()).isEqualTo(EstablishmentStatus.TERMINATED);
            assertThat(c.getRejectionReason()).isEqualTo(RejectionReason.ESTABLISHMENT_TIMEOUT);
        }
        assertThat(repository.find(broken).orElseThrow().getEstablishmentStatus())
                .isEqualTo(EstablishmentStatus.CREATED);
        assertThat(repository.find(fresh).orElseThrow().getEstablishmentStatus())
                .isEqualTo(EstablishmentStatus.CREATED);
        assertThat(repository.find(finalized).orElseThrow().getEstablishmentStatus())
                .isEqualTo(EstablishmentStatus.FINALIZED);
        job.run();
        assertThat(repository.find(broken).orElseThrow().getEstablishmentStatus())
                .isEqualTo(EstablishmentStatus.TERMINATED);
        awaitCalls("connector", "/notifications/" + stale.get(5), 2);
        assertThat(FAKE.calls("connector", "/notifications/" + stale.get(5))
                        .get(1)
                        .body())
                .contains("ESTABLISHMENT_TIMEOUT");
    }
}
