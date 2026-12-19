package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.SchedulerLock;
import eu.simpl.contract.manager.config.ManagerProperties;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.RejectionReason;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.store.UsageContractRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Establishment timeout (D41): ends every establishment that has not changed for ESTABLISHMENT_TIMEOUT, on one replica
 * at a time, paging through all candidates so a record that cannot be closed never holds back the others.
 */
@Component
public class EstablishmentTimeoutJob {

    static final long LOCK_KEY = 4_107_001L;
    static final int PAGE = 100;
    private static final Logger LOG = LoggerFactory.getLogger(EstablishmentTimeoutJob.class);

    private final UsageContractRepository contracts;
    private final EstablishmentService establishment;
    private final Notifications notifications;
    private final SchedulerLock lock;
    private final TransactionTemplate tx;
    private final ManagerProperties properties;
    private final Clock clock;

    public EstablishmentTimeoutJob(
            UsageContractRepository contracts,
            EstablishmentService establishment,
            Notifications notifications,
            SchedulerLock lock,
            TransactionTemplate tx,
            ManagerProperties properties,
            Clock clock) {
        this.contracts = contracts;
        this.establishment = establishment;
        this.notifications = notifications;
        this.lock = lock;
        this.tx = tx;
        this.properties = properties;
        this.clock = clock;
    }

    @Scheduled(cron = "${contract.establishment-timeout-cron}")
    public void scheduled() {
        lock.runExclusive(LOCK_KEY, this::runRound);
    }

    /** One round over all candidates. */
    public void runRound() {
        Instant limit = clock.instant().minus(properties.establishmentTimeout());
        String after = "";
        List<String> page;
        do {
            page = contracts.establishmentTimeoutCandidates(limit, after, PAGE);
            for (String id : page) {
                terminate(id, limit);
            }
            after = page.isEmpty() ? after : page.get(page.size() - 1);
        } while (page.size() == PAGE);
    }

    private void terminate(String contractNegotiationId, Instant limit) {
        try {
            tx.executeWithoutResult(
                    status -> contracts.find(contractNegotiationId).ifPresent(record -> {
                        if (!expired(record, limit)) {
                            return;
                        }
                        record.terminateEstablishment();
                        record.rejectionReason = RejectionReason.ESTABLISHMENT_TIMEOUT;
                        establishment.save(record);
                        notifications.connector(
                                ConnectorNotification.NEGOTIATION_TERMINATED,
                                contractNegotiationId,
                                Map.of("rejectionReason", RejectionReason.ESTABLISHMENT_TIMEOUT.name()));
                        LOG.atInfo()
                                .addKeyValue("contractNegotiationId", contractNegotiationId)
                                .log("Establishment ended by the establishment timeout");
                    }));
        } catch (RuntimeException e) {
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("Establishment timeout could not end this usage contract; next round tries again");
        }
    }

    static boolean expired(UsageContract record, Instant limit) {
        boolean open = record.side == Side.PROVIDER
                ? record.establishmentStatus == EstablishmentStatus.INITIATED
                        || record.establishmentStatus == EstablishmentStatus.CREATED
                        || record.establishmentStatus == EstablishmentStatus.FINALIZING
                : record.establishmentStatus == EstablishmentStatus.FINALIZING;
        return open && !record.lastUpdatedDate.isAfter(limit);
    }
}
