package eu.simpl.contract.manager.store;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The background task table (outbox). Claiming leases due tasks with SKIP LOCKED, so replicas share the work and a
 * task that keeps failing never holds back the ones behind it (each claim moves it to the back).
 */
@Repository
public class TaskRepository {

    private final JdbcClient jdbc;

    public TaskRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Adds a task, normally inside the transaction of the change it follows.
     *
     * @param kind kind
     * @param contractNegotiationId usage contract
     * @param payload JSON payload
     * @param correlationId correlation id
     * @param traceParent traceparent of the current request, may be null
     * @param notBefore earliest start
     */
    public void enqueue(
            TaskKind kind,
            String contractNegotiationId,
            String payload,
            String correlationId,
            String traceParent,
            Instant notBefore) {
        jdbc.sql("insert into background_task (kind, contract_negotiation_id, payload, correlation_id, trace_parent,"
                        + " attempts, status, next_attempt_at, created_at) values (:kind, :id, :payload,"
                        + " :correlationId, :traceParent, 0, 'PENDING', :next, :now)")
                .param("kind", kind.name())
                .param("id", contractNegotiationId)
                .param("payload", payload)
                .param("correlationId", correlationId)
                .param("traceParent", traceParent)
                .param("next", Timestamp.from(notBefore))
                .param("now", Timestamp.from(Instant.now()))
                .update();
    }

    /**
     * Claims due tasks, oldest due first, and leases them.
     *
     * @param limit maximum number
     * @param now current time
     * @param lease how long the claim holds
     * @return the claimed tasks
     */
    public List<BackgroundTask> claimDue(int limit, Instant now, Duration lease) {
        return jdbc.sql("update background_task set next_attempt_at = :leaseUntil where id in (select id from"
                        + " background_task where status = 'PENDING' and next_attempt_at <= :now order by"
                        + " next_attempt_at, id limit :limit for update skip locked) returning id, kind,"
                        + " contract_negotiation_id, payload, correlation_id, trace_parent, attempts, created_at")
                .param("leaseUntil", Timestamp.from(now.plus(lease)))
                .param("now", Timestamp.from(now))
                .param("limit", limit)
                .query((rs, row) -> new BackgroundTask(
                        rs.getLong("id"),
                        TaskKind.valueOf(rs.getString("kind")),
                        rs.getString("contract_negotiation_id"),
                        rs.getString("payload"),
                        rs.getString("correlation_id"),
                        rs.getString("trace_parent"),
                        rs.getInt("attempts"),
                        rs.getTimestamp("created_at").toInstant()))
                .list();
    }

    public void done(long id) {
        jdbc.sql("delete from background_task where id = :id").param("id", id).update();
    }

    public void retryAt(long id, int attempts, Instant next) {
        jdbc.sql("update background_task set attempts = :attempts, next_attempt_at = :next where id = :id")
                .param("attempts", attempts)
                .param("next", Timestamp.from(next))
                .param("id", id)
                .update();
    }

    public void failed(long id, int attempts) {
        jdbc.sql("update background_task set attempts = :attempts, status = 'FAILED' where id = :id")
                .param("attempts", attempts)
                .param("id", id)
                .update();
    }

    public long countPending() {
        return jdbc.sql("select count(*) from background_task where status = 'PENDING'")
                .query(Long.class)
                .single();
    }
}
