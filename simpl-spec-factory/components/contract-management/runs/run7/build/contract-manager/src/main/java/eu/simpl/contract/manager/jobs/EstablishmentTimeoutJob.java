package eu.simpl.contract.manager.jobs;

import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.manager.config.Settings;
import eu.simpl.contract.manager.domain.Enums.EstablishmentStatus;
import eu.simpl.contract.manager.domain.Enums.NotificationType;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.service.Metrics;
import eu.simpl.contract.manager.service.Outbox;
import eu.simpl.contract.manager.store.ContractStore;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Establishment timeout (D41): ends records that have not changed for ESTABLISHMENT_TIMEOUT. One replica at a time
 * (ShedLock in the database, lock at most 30 s). Pages through the whole backlog with a keyset, so every record gets
 * its turn in each round even when some keep failing.
 */
@Component
public class EstablishmentTimeoutJob {
    static final int PAGE = 100;
    private static final Logger LOG = LoggerFactory.getLogger(EstablishmentTimeoutJob.class);
    private final ContractStore store;
    private final Outbox outbox;
    private final Settings settings;
    private final TransactionTemplate tx;
    private final Metrics metrics;

    public EstablishmentTimeoutJob(
            ContractStore store, Outbox outbox, Settings settings, TransactionTemplate tx, Metrics metrics) {
        this.store = store;
        this.outbox = outbox;
        this.settings = settings;
        this.tx = tx;
        this.metrics = metrics;
    }

    @Scheduled(cron = "${app.establishment-timeout-cron}")
    @SchedulerLock(name = "establishment-timeout", lockAtMostFor = "PT30S", lockAtLeastFor = "PT1S")
    public void run() {
        try {
            runOnce(Times.now());
        } catch (RuntimeException e) {
            LOG.atWarn()
                    .addKeyValue("exception", e.getClass().getSimpleName())
                    .log("establishment timeout round stopped");
        }
    }

    /** One round; answers how many records were terminated. */
    public int runOnce(Instant now) {
        Instant before = now.minus(settings.establishmentTimeout);
        Instant afterDate = Instant.EPOCH;
        String afterId = "";
        int done = 0;
        while (true) {
            List<UsageContract> page = store.establishmentTimedOut(before, afterDate, afterId, PAGE);
            if (page.isEmpty()) {
                return done;
            }
            // The cursor is read before terminate() changes lastUpdatedDate, or the next page would be skipped.
            UsageContract last = page.get(page.size() - 1);
            Instant nextDate = last.lastUpdatedDate;
            String nextId = last.contractNegotiationId;
            for (UsageContract c : page) {
                done += terminate(c) ? 1 : 0;
            }
            if (page.size() < PAGE) {
                return done;
            }
            afterDate = nextDate;
            afterId = nextId;
        }
    }

    boolean terminate(UsageContract c) {
        try {
            Boolean ok = tx.execute(s -> {
                c.establishment(EstablishmentStatus.TERMINATED);
                c.decisionStartedAt = null;
                c.lastUpdatedDate = Times.now();
                if (!store.update(c)) {
                    return false;
                }
                outbox.notifyConnector(
                        NotificationType.NEGOTIATION_TERMINATED,
                        c.contractNegotiationId,
                        Map.of("rejectionReason", RejectionReason.ESTABLISHMENT_TIMEOUT));
                return true;
            });
            metrics.timeout(Boolean.TRUE.equals(ok) ? "terminated" : "failed").increment();
            return Boolean.TRUE.equals(ok);
        } catch (RuntimeException e) {
            metrics.timeout("failed").increment();
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", c.contractNegotiationId)
                    .log("establishment timeout failed for one record");
            return false;
        }
    }
}
