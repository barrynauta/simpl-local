package eu.simpl.contract.manager.store;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Work that runs after a commit (outbox). Claimed with SKIP LOCKED and a lease, ordered by the next attempt time, so a
 * task that keeps failing moves to the back and never holds back the others (REG lesson, Off-boarding run 6).
 */
@Repository
public class TaskStore {
    /** A claimed task. */
    public record Task(
            long id,
            String kind,
            String contractNegotiationId,
            String payload,
            String correlationId,
            int attempts,
            int maxAttempts,
            String traceId) {}

    private final JdbcClient jdbc;

    public TaskStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void enqueue(
            String kind,
            String contractNegotiationId,
            String payload,
            String correlationId,
            int maxAttempts,
            Instant now) {
        jdbc.sql(
                        "INSERT INTO task (kind, contract_negotiation_id, payload, correlation_id, trace_id, attempts, max_attempts,"
                                + " status, next_attempt_at, created_at) VALUES (:k, :c, :p, :corr, :trace, 0, :m, 'PENDING', :t, :t)")
                .param("trace", eu.simpl.contract.common.web.Correlation.currentTraceId())
                .param("k", kind)
                .param("c", contractNegotiationId)
                .param("p", payload)
                .param("corr", correlationId)
                .param("m", maxAttempts)
                .param("t", Timestamp.from(now))
                .update();
    }

    /** Claims up to n due tasks for a lease; a crashed worker's tasks come back when the lease ends. */
    public List<Task> claim(int n, Instant now, Duration lease) {
        if (n <= 0) {
            return List.of();
        }
        return jdbc.sql("UPDATE task SET locked_until = :until, attempts = attempts + 1 WHERE id IN ("
                        + " SELECT id FROM task WHERE status = 'PENDING' AND next_attempt_at <= :now"
                        + " AND (locked_until IS NULL OR locked_until < :now) ORDER BY next_attempt_at, id LIMIT :n"
                        + " FOR UPDATE SKIP LOCKED) RETURNING id, kind, contract_negotiation_id, payload, correlation_id,"
                        + " attempts, max_attempts, trace_id")
                .param("until", Timestamp.from(now.plus(lease)))
                .param("now", Timestamp.from(now))
                .param("n", n)
                .query((rs, i) -> new Task(
                        rs.getLong("id"),
                        rs.getString("kind"),
                        rs.getString("contract_negotiation_id"),
                        rs.getString("payload"),
                        rs.getString("correlation_id"),
                        rs.getInt("attempts"),
                        rs.getInt("max_attempts"),
                        rs.getString("trace_id")))
                .list();
    }

    public void done(long id) {
        jdbc.sql("DELETE FROM task WHERE id = :id").param("id", id).update();
    }

    /** Puts a task back without counting the claim as an attempt (the call was never made). */
    public void deferAt(long id, Instant at) {
        jdbc.sql(
                        "UPDATE task SET next_attempt_at = :t, locked_until = NULL, attempts = GREATEST(attempts - 1, 0) WHERE id = :id")
                .param("t", Timestamp.from(at))
                .param("id", id)
                .update();
    }

    public void retryAt(long id, Instant at) {
        jdbc.sql("UPDATE task SET next_attempt_at = :t, locked_until = NULL WHERE id = :id")
                .param("t", Timestamp.from(at))
                .param("id", id)
                .update();
    }

    public void giveUp(long id) {
        jdbc.sql("UPDATE task SET status = 'FAILED', locked_until = NULL WHERE id = :id")
                .param("id", id)
                .update();
    }

    public long pending() {
        return jdbc.sql("SELECT count(*) FROM task WHERE status = 'PENDING'")
                .query(Long.class)
                .single();
    }
}
