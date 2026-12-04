package eu.simpl.onboarding.jobs;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.function.IntSupplier;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Runs one background job under a PostgreSQL advisory lock so that one replica runs each job run (decision E7, Q5),
 * inside an observation (trace id in the logs) and with metrics for runs, items handled and failures (Q8).
 */
@Component
public class JobRunner {

    private static final Logger LOG = LoggerFactory.getLogger(JobRunner.class);

    private final DataSource dataSource;
    private final MeterRegistry meters;
    private final ObservationRegistry observations;

    public JobRunner(DataSource dataSource, MeterRegistry meters, ObservationRegistry observations) {
        this.dataSource = dataSource;
        this.meters = meters;
        this.observations = observations;
    }

    /**
     * Runs a job if no other replica holds its lock.
     *
     * @param name the job name
     * @param lockKey the advisory lock key
     * @param job the work; returns the number of items handled
     */
    public void run(String name, long lockKey, IntSupplier job) {
        Observation.createNotStarted("onboarding.job", observations)
                .lowCardinalityKeyValue("job", name)
                .observe(() -> runLocked(name, lockKey, job));
    }

    private void runLocked(String name, long lockKey, IntSupplier job) {
        try (Connection connection = dataSource.getConnection()) {
            if (!tryLock(connection, lockKey)) {
                return;
            }
            try {
                int items = job.getAsInt();
                meters.counter("onboarding.job.runs", "job", name).increment();
                meters.counter("onboarding.job.items", "job", name).increment(items);
            } catch (RuntimeException e) {
                meters.counter("onboarding.job.failures", "job", name).increment();
                LOG.error("Job {} failed; it runs again on its next interval", name, e);
            } finally {
                unlock(connection, lockKey);
            }
        } catch (SQLException | RuntimeException e) {
            meters.counter("onboarding.job.failures", "job", name).increment();
            LOG.warn("Job {} could not start: {}", name, e.getMessage());
        }
    }

    private static boolean tryLock(Connection connection, long key) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("select pg_try_advisory_lock(?)")) {
            statement.setLong(1, key);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getBoolean(1);
            }
        }
    }

    private static void unlock(Connection connection, long key) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("select pg_advisory_unlock(?)")) {
            statement.setLong(1, key);
            statement.execute();
        }
    }
}
