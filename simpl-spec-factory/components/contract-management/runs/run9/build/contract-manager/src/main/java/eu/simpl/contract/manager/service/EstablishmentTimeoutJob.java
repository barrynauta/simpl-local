package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.config.ManagerSettings;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.store.ConcurrentChangeException;
import eu.simpl.contract.manager.store.UsageContractStore;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.node.ObjectNode;

/**
 * The establishment timeout of D41: on one replica at a time (database lock), every record that did
 * not change for ESTABLISHMENT_TIMEOUT and still waits is terminated. The round pages through the whole
 * backlog with a cursor, so a record that cannot be changed never holds back the others.
 */
@Component
public class EstablishmentTimeoutJob {

    static final int PAGE = 100;
    private static final Logger LOG = LoggerFactory.getLogger(EstablishmentTimeoutJob.class);

    private final UsageContractStore store;
    private final Outbox outbox;
    private final Json json;
    private final Clock clock;
    private final TransactionTemplate tx;
    private final ManagerSettings settings;

    public EstablishmentTimeoutJob(
            UsageContractStore store,
            Outbox outbox,
            Json json,
            Clock clock,
            TransactionTemplate tx,
            ManagerSettings settings) {
        this.store = store;
        this.outbox = outbox;
        this.json = json;
        this.clock = clock;
        this.tx = tx;
        this.settings = settings;
    }

    @Scheduled(cron = "${ESTABLISHMENT_TIMEOUT_CRON:0 0 2 * * *}")
    @SchedulerLock(name = "establishmentTimeout", lockAtMostFor = "PT30S", lockAtLeastFor = "PT1S")
    public void run() {
        try {
            int terminated = runRound();
            if (terminated > 0) {
                LOG.atInfo().addKeyValue("terminated", terminated).log("establishment timeout round finished");
            }
        } catch (RuntimeException e) {
            LOG.atWarn().setCause(e).log("establishment timeout round could not run");
        }
    }

    int runRound() {
        Instant now = clock.instant();
        Instant cutoff = now.minus(settings.establishmentTimeout());
        Instant afterUpdated = Instant.EPOCH;
        String afterId = "";
        int terminated = 0;
        List<UsageContract> page;
        do {
            page = store.findStalled(cutoff, afterUpdated, afterId, PAGE);
            for (UsageContract record : page) {
                if (terminate(record, cutoff)) {
                    terminated++;
                }
            }
            if (!page.isEmpty()) {
                UsageContract last = page.get(page.size() - 1);
                afterUpdated = last.lastUpdatedDate;
                afterId = last.contractNegotiationId;
            }
        } while (page.size() == PAGE);
        return terminated;
    }

    boolean terminate(UsageContract candidate, Instant cutoff) {
        try {
            return Boolean.TRUE.equals(tx.execute(status -> {
                UsageContract record =
                        store.find(candidate.contractNegotiationId).orElse(null);
                if (record == null
                        || record.version != candidate.version
                        || record.isFinal()
                        || record.lastUpdatedDate.isAfter(cutoff)) {
                    return false;
                }
                record.establish(EstablishmentStatus.TERMINATED);
                record.decisionStartedAt = null;
                record.lastUpdatedDate = clock.instant();
                store.update(record);
                ObjectNode payload = json.object();
                payload.put("rejectionReason", RejectionReason.ESTABLISHMENT_TIMEOUT.name());
                outbox.notifyConnector("NEGOTIATION_TERMINATED", record.contractNegotiationId, payload);
                return true;
            }));
        } catch (ConcurrentChangeException e) {
            return false;
        } catch (RuntimeException e) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", candidate.contractNegotiationId)
                    .setCause(e)
                    .log("establishment timeout could not terminate this record; the next round tries again");
            return false;
        }
    }
}
