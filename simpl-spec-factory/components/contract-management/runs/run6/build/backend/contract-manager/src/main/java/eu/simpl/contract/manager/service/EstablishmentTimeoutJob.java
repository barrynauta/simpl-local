package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.client.ConnectorNotifier;
import eu.simpl.contract.manager.config.CmProperties;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.persistence.UsageContractRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

/**
 * Establishment timeout (D41): ends every record that has not changed for ESTABLISHMENT_TIMEOUT. Pages through the
 * whole backlog by (lastUpdatedDate, id), so a record that cannot be ended never holds back the ones behind it.
 */
@Component
public class EstablishmentTimeoutJob {

    static final int PAGE = 100;
    private static final Logger LOG = LoggerFactory.getLogger(EstablishmentTimeoutJob.class);

    private final UsageContractRepository repository;
    private final ConnectorNotifier notifier;
    private final TransactionTemplate tx;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final Duration timeout;

    public EstablishmentTimeoutJob(
            UsageContractRepository repository,
            ConnectorNotifier notifier,
            TransactionTemplate tx,
            ObjectMapper mapper,
            Clock clock,
            CmProperties props) {
        this.repository = repository;
        this.notifier = notifier;
        this.tx = tx;
        this.mapper = mapper;
        this.clock = clock;
        this.timeout = props.establishmentTimeout();
    }

    @Scheduled(cron = "${cm.establishment-timeout-cron}")
    @SchedulerLock(name = "establishmentTimeout")
    public void run() {
        runOnce();
    }

    /** One round over the whole backlog; returns the number of records ended. */
    public int runOnce() {
        Instant limit = clock.instant().minus(timeout);
        Instant afterDate = Instant.EPOCH;
        String afterId = "";
        int ended = 0;
        List<UsageContract> page;
        do {
            page = repository.staleEstablishing(limit, afterDate, afterId, PAGE);
            for (UsageContract record : page) {
                afterDate = record.getLastUpdatedDate();
                afterId = record.getContractNegotiationId();
                ended += end(record) ? 1 : 0;
            }
        } while (page.size() == PAGE);
        return ended;
    }

    boolean end(UsageContract record) {
        try {
            Boolean done = tx.execute(status -> {
                record.establishmentTimedOut(clock.instant().truncatedTo(ChronoUnit.MICROS));
                if (!repository.update(record)) {
                    return false;
                }
                notifier.notifyAfterCommit(
                        record.getContractNegotiationId(),
                        "NEGOTIATION_TERMINATED",
                        mapper.createObjectNode().put("rejectionReason", RejectionReason.ESTABLISHMENT_TIMEOUT.name()));
                return true;
            });
            return Boolean.TRUE.equals(done);
        } catch (RuntimeException e) {
            LOG.atError()
                    .addKeyValue("contractNegotiationId", record.getContractNegotiationId())
                    .setCause(e)
                    .log("Establishment timeout could not end the usage contract");
            return false;
        }
    }
}
