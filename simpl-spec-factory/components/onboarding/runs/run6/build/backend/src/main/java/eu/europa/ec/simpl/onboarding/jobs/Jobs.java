package eu.europa.ec.simpl.onboarding.jobs;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled jobs (D12, D13, D7). Each run takes a database lock so one instance runs it, and walks the whole backlog
 * page by page (keyset on the id): an item that fails is logged and passed, so it never blocks the others.
 */
@Component
public class Jobs {

    private static final Logger LOG = LoggerFactory.getLogger(Jobs.class);
    /** The nil UUID: the lowest value in PostgreSQL uuid order (unsigned, byte by byte). */
    static final UUID FIRST = new UUID(0L, 0L);

    private final JobSteps steps;
    private final OnboardingProperties props;
    private final Map<String, Counter> counters = new HashMap<>();

    /** Job item counters are registered here, so they read 0 from the start. */
    public Jobs(JobSteps steps, OnboardingProperties props, MeterRegistry registry) {
        this.steps = steps;
        this.props = props;
        for (String job : new String[] {"expiry", "stuck evaluation", "retention", "account deletion"}) {
            for (String outcome : new String[] {"done", "failed"}) {
                counters.put(
                        job + "/" + outcome,
                        Counter.builder("onboarding.job.items")
                                .description("Items handled by the background jobs")
                                .tag("job", job.replace(' ', '-'))
                                .tag("outcome", outcome)
                                .register(registry));
            }
        }
    }

    private void count(String job, boolean done) {
        counters.get(job + "/" + (done ? "done" : "failed")).increment();
    }

    @Scheduled(
            fixedDelayString = "${onboarding.expiry-job-interval}",
            initialDelayString = "${onboarding.job-initial-delay:PT5S}")
    @SchedulerLock(name = "onboarding-expiry")
    public void expiry() {
        guarded("expiry", () -> {
            expiryRun(steps.now());
        });
    }

    /** One pass of the expiry job; returns the number of expired requests. */
    public int expiryRun(Instant now) {
        int done = 0;
        UUID after = FIRST;
        while (true) {
            var ids = steps.expiredAfter(after, now);
            if (ids.isEmpty()) {
                return done;
            }
            for (UUID id : ids) {
                done += item("expiry", id, () -> steps.expire(id, now));
            }
            after = ids.get(ids.size() - 1);
            if (ids.size() < props.jobPageSize()) {
                return done;
            }
        }
    }

    @Scheduled(
            fixedDelayString = "${onboarding.stuck-job-interval}",
            initialDelayString = "${onboarding.job-initial-delay:PT5S}")
    @SchedulerLock(name = "onboarding-stuck-evaluation")
    public void stuck() {
        guarded("stuck evaluation", () -> {
            stuckRun(steps.now());
        });
    }

    public int stuckRun(Instant now) {
        Instant before = now.minus(props.evaluationTimeout());
        int done = 0;
        UUID after = FIRST;
        while (true) {
            var ids = steps.stuckAfter(after, before);
            if (ids.isEmpty()) {
                return done;
            }
            for (UUID id : ids) {
                done += item("stuck evaluation", id, () -> steps.recover(id, before));
            }
            after = ids.get(ids.size() - 1);
            if (ids.size() < props.jobPageSize()) {
                return done;
            }
        }
    }

    @Scheduled(
            fixedDelayString = "${onboarding.retention-job-interval}",
            initialDelayString = "${onboarding.job-initial-delay:PT10S}")
    @SchedulerLock(name = "onboarding-retention")
    public void retention() {
        guarded("retention", () -> {
            retentionRun(steps.now());
        });
    }

    public int retentionRun(Instant now) {
        Instant before = now.minus(props.retentionPeriod());
        int done = 0;
        UUID after = FIRST;
        while (true) {
            var ids = steps.retentionAfter(after, before);
            if (ids.isEmpty()) {
                return done;
            }
            for (UUID id : ids) {
                done += item("retention", id, () -> steps.retain(id, before));
            }
            after = ids.get(ids.size() - 1);
            if (ids.size() < props.jobPageSize()) {
                return done;
            }
        }
    }

    @Scheduled(
            fixedDelayString = "${onboarding.account-deletion-job-interval}",
            initialDelayString = "${onboarding.job-initial-delay:PT5S}")
    @SchedulerLock(name = "onboarding-account-deletion")
    public void accountDeletion() {
        guarded("account deletion", () -> {
            accountDeletionRun();
        });
    }

    public int accountDeletionRun() {
        int done = 0;
        String after = "";
        while (true) {
            var subs = steps.accountsAfter(after);
            if (subs.isEmpty()) {
                return done;
            }
            for (String sub : subs) {
                try {
                    if (steps.deleteAccount(sub)) {
                        done++;
                        count("account deletion", true);
                    }
                } catch (RuntimeException e) {
                    count("account deletion", false);
                    LOG.warn("Account deletion job: account not deleted yet: {}", e.getMessage());
                    try {
                        steps.markAccountAttempt(sub);
                    } catch (RuntimeException ignored) {
                        // store down: the next run tries again
                    }
                }
            }
            after = subs.get(subs.size() - 1);
            if (subs.size() < props.jobPageSize()) {
                return done;
            }
        }
    }

    private interface Step {
        boolean run();
    }

    private int item(String job, UUID id, Step step) {
        try {
            if (step.run()) {
                count(job, true);
                return 1;
            }
            return 0;
        } catch (RuntimeException e) {
            count(job, false);
            LOG.warn("{} job: request {} skipped: {}", job, id, e.getMessage());
            return 0;
        }
    }

    private static void guarded(String job, Runnable run) {
        try {
            run.run();
        } catch (RuntimeException e) {
            LOG.warn("{} job run stopped: {}", job, e.getMessage());
        }
    }
}
