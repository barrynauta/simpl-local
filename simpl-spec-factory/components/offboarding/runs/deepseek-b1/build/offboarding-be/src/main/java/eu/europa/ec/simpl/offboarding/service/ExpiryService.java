package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.observability.TraceContext;
import eu.europa.ec.simpl.offboarding.store.OffboardingStore;
import java.util.List;
import java.util.UUID;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Marks every PENDING forced request past its expiry as EXPIRED (D146, OFFB-25 AC6). */
@Service
public class ExpiryService {

    private static final Logger log = LoggerFactory.getLogger(ExpiryService.class);

    private final OffboardingStore store;
    private final DomainClock clock;
    private final Metrics metrics;

    public ExpiryService(OffboardingStore store, DomainClock clock, Metrics metrics) {
        this.store = store;
        this.clock = clock;
        this.metrics = metrics;
    }

    @Scheduled(fixedDelayString = "${offboarding.expiry-job-interval}")
    @SchedulerLock(name = "offboarding-expiry", lockAtMostFor = "PT60S", lockAtLeastFor = "PT0S")
    public void expire() {
        try (var ignored = TraceContext.startJob()) {
            metrics.jobRun("expiry");
            try {
                List<UUID> expired = store.expireForcedRequests(clock.now());
                for (int i = 0; i < expired.size(); i++) {
                    metrics.jobItem("expiry");
                }
            } catch (DataAccessException e) {
                metrics.jobFailure("expiry");
                log.warn("Expiry job failed", e);
            }
        }
    }
}
