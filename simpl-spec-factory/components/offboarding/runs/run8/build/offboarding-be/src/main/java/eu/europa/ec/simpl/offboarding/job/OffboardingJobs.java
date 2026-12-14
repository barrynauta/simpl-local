package eu.europa.ec.simpl.offboarding.job;

import eu.europa.ec.simpl.offboarding.config.DomainClock;
import eu.europa.ec.simpl.offboarding.service.OffboardingMetrics;
import eu.europa.ec.simpl.offboarding.store.ForcedRequestStore;
import eu.europa.ec.simpl.offboarding.store.RetentionStore;
import java.time.Period;
import java.time.ZoneOffset;
import lombok.extern.log4j.Log4j2;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * The scheduled jobs (AD-24, D146, OB-R13 retention, AD-13 relay). Each one runs on one instance at a time
 * (ShedLock, lockAtMostFor no longer than the lock TTL) and counts runs, items and failures (D139).
 */
@Log4j2
@Component
public class OffboardingJobs {

    private final ForcedRequestStore requests;
    private final RecoveryJob recovery;
    private final RelayJob relay;
    private final RetentionStore retention;
    private final DomainClock clock;
    private final OffboardingMetrics metrics;
    private final Period auditRetention;

    public OffboardingJobs(
            ForcedRequestStore requests,
            RecoveryJob recovery,
            RelayJob relay,
            RetentionStore retention,
            DomainClock clock,
            OffboardingMetrics metrics,
            @Value("${offboarding.audit-retention}") Period auditRetention) {
        this.requests = requests;
        this.recovery = recovery;
        this.relay = relay;
        this.retention = retention;
        this.clock = clock;
        this.metrics = metrics;
        this.auditRetention = auditRetention;
    }

    @Scheduled(fixedDelayString = "${offboarding.jobs.expiry-interval}")
    @SchedulerLock(name = "offboarding-expiry", lockAtMostFor = "${offboarding.job-lock-at-most-for}")
    public void expiry() {
        run("expiry", () -> requests.expire(clock.instant()));
    }

    @Scheduled(fixedDelayString = "${offboarding.jobs.recovery-interval}")
    @SchedulerLock(name = "offboarding-recovery", lockAtMostFor = "${offboarding.job-lock-at-most-for}")
    public void recovery() {
        run("recovery", recovery::run);
    }

    @Scheduled(fixedDelayString = "${offboarding.jobs.relay-interval}")
    @SchedulerLock(name = "offboarding-relay", lockAtMostFor = "${offboarding.job-lock-at-most-for}")
    public void relay() {
        run("relay", relay::run);
    }

    @Scheduled(fixedDelayString = "${offboarding.jobs.retention-interval}")
    @SchedulerLock(name = "offboarding-retention", lockAtMostFor = "${offboarding.job-lock-at-most-for}")
    public void retention() {
        run(
                "retention",
                () -> retention.purge(clock.instant()
                        .atOffset(ZoneOffset.UTC)
                        .minus(auditRetention)
                        .toInstant()));
    }

    /** One job run; a failure is counted and logged, never thrown (REG-006). */
    void run(String job, java.util.function.IntSupplier work) {
        metrics.jobRun(job);
        try {
            int items = work.getAsInt();
            metrics.jobItems(job, items);
            if (items > 0) {
                log.info("Job {} handled {} items", job, items);
            }
        } catch (RuntimeException e) {
            metrics.jobFailure(job);
            log.warn("Job {} failed: {}", job, e.toString());
        }
    }
}
