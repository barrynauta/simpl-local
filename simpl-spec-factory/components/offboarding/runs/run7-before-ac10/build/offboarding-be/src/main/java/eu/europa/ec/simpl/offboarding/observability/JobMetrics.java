package eu.europa.ec.simpl.offboarding.observability;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Job metrics of D139: runs, items and failures per job. */
public class JobMetrics {
    private static final Logger LOG = LogManager.getLogger(JobMetrics.class);
    private final MeterRegistry registry;

    /** The scheduled jobs; their counters exist from the start at 0, also on an instance that has not run them yet. */
    public static final java.util.List<String> JOBS = java.util.List.of("expiry", "recovery", "relay", "retention");

    public JobMetrics(MeterRegistry registry) {
        this.registry = registry;
        for (String job : JOBS) {
            registry.counter("offboarding_job_runs_total", "job", job);
            registry.counter("offboarding_job_items_total", "job", job);
        }
    }

    public void run(String job) {
        registry.counter("offboarding_job_runs_total", "job", job).increment();
    }

    public void items(String job, int count) {
        registry.counter("offboarding_job_items_total", "job", job).increment(count);
    }

    /** A failed item, logged with which item failed and why (CODE-20). */
    public void failure(String job, String item, String why) {
        registry.counter("offboarding_job_failures_total", "job", job).increment();
        LOG.warn(new LogEvent("job " + job + ": item " + item + " failed: " + why, Map.of("job", job, "item", item)));
    }
}
