package eu.simpl.contract.common;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Keeps a scheduled job to one replica at a time with a PostgreSQL session advisory lock (Q5, D15, D41). The lock
 * ends with the round, or with the connection when an instance dies, so it never outlives a killed instance.
 */
public class SchedulerLock {

    private static final Logger LOG = LoggerFactory.getLogger(SchedulerLock.class);

    private final DataSource dataSource;

    public SchedulerLock(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Runs the job when no other replica holds the lock.
     *
     * @param key lock key
     * @param job the round
     * @return true when the job ran
     */
    public boolean runExclusive(long key, Runnable job) {
        try (Connection connection = dataSource.getConnection()) {
            if (!call(connection, "select pg_try_advisory_lock(?)", key)) {
                return false;
            }
            try {
                job.run();
                return true;
            } finally {
                call(connection, "select pg_advisory_unlock(?)", key);
            }
        } catch (SQLException e) {
            LOG.atError().setCause(e).log("Scheduler lock not available; the round is skipped");
            return false;
        }
    }

    private static boolean call(Connection connection, String sql, long key) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, key);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }
}
