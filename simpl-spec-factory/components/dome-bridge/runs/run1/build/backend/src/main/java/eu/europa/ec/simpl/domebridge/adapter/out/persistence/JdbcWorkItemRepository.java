package eu.europa.ec.simpl.domebridge.adapter.out.persistence;

import eu.europa.ec.simpl.domebridge.application.port.WorkItemRepository;
import eu.europa.ec.simpl.domebridge.domain.WorkItem;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Work items with a lease; the clock of the database decides, so replicas need no common clock. */
@Repository
class JdbcWorkItemRepository implements WorkItemRepository {

    private static final double MILLIS = 1000.0;

    private final JdbcClient jdbc;

    JdbcWorkItemRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(
            WorkItem.Kind kind,
            String aiServiceId,
            String payload,
            boolean audited,
            String requestedBy,
            String correlationId) {
        jdbc.sql("""
                        INSERT INTO work_item
                            (kind, ai_service_id, payload, audited, requested_by, correlation_id, next_attempt_at, created_at)
                        VALUES (:kind, :aiServiceId, :payload, :audited, :requestedBy, :correlationId, now(), now())""")
                .param("kind", kind.name())
                .param("aiServiceId", aiServiceId)
                .param("payload", payload)
                .param("audited", audited)
                .param("requestedBy", requestedBy)
                .param("correlationId", correlationId)
                .update();
    }

    @Override
    public Optional<WorkItem> claim(Duration lease) {
        return jdbc.sql("""
                        UPDATE work_item AS item
                        SET lease_owner = :owner,
                            lease_until = clock_timestamp() + make_interval(secs => :lease),
                            attempts = item.attempts
                                + CASE WHEN due.lease_owner IS NULL AND item.lookup_attempts = 0
                                            AND item.kind <> 'DEACTIVATE' THEN 1 ELSE 0 END,
                            lookup_attempts = item.lookup_attempts
                                + CASE WHEN due.lease_owner IS NULL AND item.lookup_attempts > 0 THEN 1 ELSE 0 END
                        FROM (SELECT id, lease_owner
                              FROM work_item
                              WHERE next_attempt_at <= clock_timestamp()
                                AND (lease_until IS NULL OR lease_until < clock_timestamp())
                              ORDER BY next_attempt_at, id
                              LIMIT 1
                              FOR UPDATE SKIP LOCKED) AS due
                        WHERE item.id = due.id
                        RETURNING item.*""")
                .param("owner", UUID.randomUUID().toString())
                .param("lease", seconds(lease))
                .query((row, number) -> map(row))
                .optional();
    }

    @Override
    public boolean saveProgress(WorkItem item, Duration lease) {
        return bind(jdbc.sql("""
                        UPDATE work_item
                        SET attempts = :attempts, lookup_attempts = :lookupAttempts, create_sent = :createSent,
                            last_error = :lastError, sweep_started = :sweepStarted,
                            lease_until = clock_timestamp() + make_interval(secs => :lease)
                        WHERE id = :id AND lease_owner = :owner"""), item).param("lease", seconds(lease)).update() == 1;
    }

    @Override
    public boolean release(WorkItem item, Duration delay) {
        return bind(jdbc.sql("""
                        UPDATE work_item
                        SET attempts = :attempts, lookup_attempts = :lookupAttempts, create_sent = :createSent,
                            last_error = :lastError, sweep_started = :sweepStarted,
                            lease_owner = NULL, lease_until = NULL,
                            next_attempt_at = clock_timestamp() + make_interval(secs => :delay)
                        WHERE id = :id AND lease_owner = :owner"""), item).param("delay", seconds(delay)).update() == 1;
    }

    @Override
    public boolean remove(WorkItem item) {
        return jdbc.sql("DELETE FROM work_item WHERE id = :id AND lease_owner = :owner")
                        .param("id", item.id())
                        .param("owner", item.leaseOwner())
                        .update()
                == 1;
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, WorkItem item) {
        return sql.param("id", item.id())
                .param("owner", item.leaseOwner())
                .param("attempts", item.attempts())
                .param("lookupAttempts", item.lookupAttempts())
                .param("createSent", item.createSent())
                .param("lastError", item.lastError())
                .param("sweepStarted", item.sweepStarted());
    }

    private static double seconds(Duration duration) {
        return duration.toMillis() / MILLIS;
    }

    private static WorkItem map(ResultSet row) throws SQLException {
        return new WorkItem(
                row.getLong("id"),
                WorkItem.Kind.valueOf(row.getString("kind")),
                row.getString("ai_service_id"),
                row.getString("payload"),
                row.getInt("attempts"),
                row.getInt("lookup_attempts"),
                row.getBoolean("create_sent"),
                row.getString("last_error"),
                row.getBoolean("sweep_started"),
                row.getBoolean("audited"),
                row.getString("requested_by"),
                row.getString("correlation_id"),
                row.getString("lease_owner"));
    }
}
