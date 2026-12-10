package eu.europa.ec.simpl.offboarding.jobs;

import eu.europa.ec.simpl.offboarding.observability.JobMetrics;
import eu.europa.ec.simpl.offboarding.service.DomainClock;
import eu.europa.ec.simpl.offboarding.service.RecoveryService;
import eu.europa.ec.simpl.offboarding.service.Stores;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;

/** The scheduled jobs; each run takes a ShedLock database lock, so one instance runs it (D140, Q105). */
@RequiredArgsConstructor
public class Jobs {
    private final Stores.ForcedRequests requests;
    private final Stores.Retention retention;
    private final RecoveryService recovery;
    private final OutboxRelay relay;
    private final DomainClock clock;
    private final JobMetrics metrics;
    private final Period auditRetention;

    // A job lock left by an instance that stopped, or that could not unlock while the store was down, ends with the
    // attempt lock (Q107: recovery within the lock expiry plus one interval), never after minutes (run 7)
    @Scheduled(fixedDelayString = "${offboarding.expiry-job-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "expiry", lockAtMostFor = "${offboarding.lock-ttl}")
    public void expire() {
        withJobContext(() -> {
            metrics.run("expiry");
            metrics.items("expiry", requests.expireDue(clock.now()));
        });
    }

    @Scheduled(fixedDelayString = "${offboarding.recovery-job-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "recovery", lockAtMostFor = "${offboarding.lock-ttl}")
    public void recover() {
        withJobContext(recovery::runRound);
    }

    @Scheduled(fixedDelayString = "${offboarding.outbox-relay-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "relay", lockAtMostFor = "${offboarding.lock-ttl}")
    public void relay() {
        withJobContext(relay::runRound);
    }

    @Scheduled(fixedDelayString = "${offboarding.retention-job-interval}", initialDelayString = "PT1M")
    @SchedulerLock(name = "retention", lockAtMostFor = "PT30M")
    public void purge() {
        withJobContext(() -> {
            metrics.run("retention");
            Instant cutoff =
                    clock.now().atZone(ZoneOffset.UTC).minus(auditRetention).toInstant();
            metrics.items("retention", retention.purge(cutoff));
        });
    }

    /** Each job run gets its own correlation id (D127); a failed run is counted, never thrown. */
    static void withJobContext(Runnable run) {
        MDC.put("correlationId", UUID.randomUUID().toString());
        try {
            run.run();
        } catch (RuntimeException e) {
            org.apache.logging.log4j.LogManager.getLogger(Jobs.class).warn("job run failed: {}", e.getMessage());
        } finally {
            MDC.remove("correlationId");
        }
    }
}
