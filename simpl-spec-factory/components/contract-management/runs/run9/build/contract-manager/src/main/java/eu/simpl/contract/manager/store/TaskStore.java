package eu.simpl.contract.manager.store;

import eu.simpl.contract.manager.domain.TaskType;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.slf4j.MDC;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * The task outbox. Due tasks are claimed oldest due first with SKIP LOCKED, so several replicas share
 * the work, and a task that fails moves behind the others (it never holds back the backlog).
 */
@Repository
public class TaskStore {

    private final JdbcClient jdbc;

    public TaskStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Adds a task inside the caller's transaction, due at once. */
    public void add(TaskType type, String contractNegotiationId, String payload, Instant now) {
        jdbc.sql("INSERT INTO task (type, contract_negotiation_id, payload, attempts, next_attempt_at,"
                        + " correlation_id, created_at) VALUES (?, ?, ?, 0, ?, ?, ?)")
                .params(
                        type.name(),
                        contractNegotiationId,
                        payload,
                        UsageContractStore.ts(now),
                        MDC.get("correlationId"),
                        UsageContractStore.ts(now))
                .update();
    }

    /** Claims up to {@code limit} due tasks for {@code claimFor}. */
    @Transactional
    public List<Task> claimDue(Instant now, int limit, Duration claimFor) {
        List<Task> tasks = jdbc.sql("SELECT id, type, contract_negotiation_id, payload, attempts, correlation_id,"
                        + " created_at FROM task WHERE next_attempt_at <= ? AND (claimed_until IS NULL OR"
                        + " claimed_until < ?) ORDER BY next_attempt_at, id LIMIT ? FOR UPDATE SKIP LOCKED")
                .params(UsageContractStore.ts(now), UsageContractStore.ts(now), limit)
                .query((rs, row) -> new Task(
                        rs.getLong("id"),
                        TaskType.valueOf(rs.getString("type")),
                        rs.getString("contract_negotiation_id"),
                        rs.getString("payload"),
                        rs.getInt("attempts"),
                        rs.getString("correlation_id"),
                        UsageContractStore.instant(rs, "created_at")))
                .list();
        for (Task task : tasks) {
            jdbc.sql("UPDATE task SET claimed_until = ? WHERE id = ?")
                    .params(UsageContractStore.ts(now.plus(claimFor)), task.id())
                    .update();
        }
        return tasks;
    }

    public void delete(long id) {
        jdbc.sql("DELETE FROM task WHERE id = ?").param(id).update();
    }

    public void reschedule(long id, int attempts, Instant nextAttemptAt) {
        jdbc.sql("UPDATE task SET attempts = ?, next_attempt_at = ?, claimed_until = NULL WHERE id = ?")
                .params(attempts, UsageContractStore.ts(nextAttemptAt), id)
                .update();
    }

    public long count() {
        return jdbc.sql("SELECT count(*) FROM task").query(Long.class).single();
    }
}
