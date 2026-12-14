package eu.europa.ec.simpl.offboarding.store;

import eu.europa.ec.simpl.offboarding.domain.AttemptRecord;
import eu.europa.ec.simpl.offboarding.domain.InterruptionReason;
import eu.europa.ec.simpl.offboarding.domain.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;

/** Attempt entries in PostgreSQL; the application role may only insert and select them (E104, m27). */
@Repository
public class JdbcAttemptStore implements AttemptStore {

    static final String VOID = "VOID";

    private static final String SELECT_RECORD =
            """
            SELECT s.id, s.participant_id, s.requested_by, s.requested_at, s.reason, s.checks,
                   s.forced_request_id, s.forced_requested_by, s.forced_confirmed_by, s.forced_reason,
                   e.result, e.participant_status, e.finished_at, e.revoked_credentials, e.failed_revocations,
                   e.disabled_user_ids, e.failed_accounts, e.recovered, e.interruption_reason, o.state AS outbox_state
              FROM attempt_start s
              JOIN attempt_end e ON e.attempt_id = s.id
              LEFT JOIN email_outbox o ON o.attempt_id = s.id
            """;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final JdbcOutboxStore outbox;
    private final JdbcForcedRequestStore requests;

    public JdbcAttemptStore(
            JdbcTemplate jdbc, TransactionTemplate tx, JdbcOutboxStore outbox, JdbcForcedRequestStore requests) {
        this.jdbc = jdbc;
        this.tx = tx;
        this.outbox = outbox;
        this.requests = requests;
    }

    @Override
    public void writeStopped(Start start, End end, ForcedRequestStore.Confirmation confirmation) {
        StoreGuard.run(
                "writing a stopped attempt",
                () -> tx.executeWithoutResult(status -> {
                    insertStart(start, false);
                    insertEnd(end);
                    if (confirmation != null) {
                        requests.confirm(confirmation);
                    }
                }));
    }

    @Override
    public void writeStart(Start start, OutboxStore.Held held, ForcedRequestStore.Confirmation confirmation) {
        StoreGuard.run(
                "writing a start entry",
                () -> tx.executeWithoutResult(status -> {
                    insertStart(start, true);
                    if (held != null) {
                        outbox.hold(held, start.requestedAt());
                    }
                    if (confirmation != null) {
                        requests.confirm(confirmation);
                    }
                }));
    }

    @Override
    public void writeEnd(End end, OutboxStore.Release release) {
        StoreGuard.run(
                "writing an end entry",
                () -> tx.executeWithoutResult(status -> {
                    insertEnd(end);
                    if (release != null) {
                        outbox.release(release);
                    }
                }));
    }

    @Override
    public void writeVoid(UUID attemptId, UUID participantId, Instant at) {
        StoreGuard.run(
                "closing an attempt as void",
                () -> tx.executeWithoutResult(status -> {
                    jdbc.update(
                            "INSERT INTO attempt_end (attempt_id, participant_id, result, finished_at, revoked_credentials,"
                                    + " failed_revocations, disabled_accounts, disabled_user_ids, failed_accounts, recovered)"
                                    + " VALUES (?, ?, ?, ?, 0, 0, 0, '[]'::jsonb, 0, false)",
                            attemptId,
                            participantId,
                            VOID,
                            Timestamp.from(at));
                    outbox.release(OutboxStore.Release.drop(attemptId));
                }));
    }

    private void insertStart(Start start, boolean beforeChanges) {
        AttemptRecord.ForcedSummary forced = start.forced();
        jdbc.update(
                "INSERT INTO attempt_start (id, participant_id, requested_by, requested_at, reason, checks,"
                        + " forced_request_id, forced_requested_by, forced_confirmed_by, forced_reason, lock_token,"
                        + " before_changes) VALUES (?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?, ?, ?, ?)",
                start.id(),
                start.participantId(),
                start.requestedBy(),
                Timestamp.from(start.requestedAt()),
                start.reason(),
                JsonColumns.write(start.checks()),
                forced == null ? null : forced.id(),
                forced == null ? null : forced.requestedBy(),
                forced == null ? null : forced.confirmedBy(),
                forced == null ? null : forced.reason(),
                start.lockToken(),
                beforeChanges);
    }

    private void insertEnd(End end) {
        jdbc.update(
                "INSERT INTO attempt_end (attempt_id, participant_id, result, participant_status, finished_at,"
                        + " revoked_credentials, failed_revocations, disabled_accounts, disabled_user_ids,"
                        + " failed_accounts, recovered, interruption_reason)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?, ?, ?)",
                end.attemptId(),
                end.participantId(),
                end.result().name(),
                end.participantStatus() == null ? null : end.participantStatus().name(),
                Timestamp.from(end.finishedAt()),
                end.revoked(),
                end.failedRevocations(),
                end.disabledUserIds().size(),
                JsonColumns.write(end.disabledUserIds()),
                end.failedAccounts(),
                end.recovered(),
                end.interruptionReason() == null
                        ? null
                        : end.interruptionReason().name());
    }

    @Override
    public Optional<AttemptRecord> find(UUID participantId, UUID attemptId) {
        return StoreGuard.call("reading an attempt", () -> jdbc
                .query(
                        SELECT_RECORD + " WHERE s.id = ? AND s.participant_id = ? AND e.result <> 'VOID'",
                        this::mapRecord,
                        attemptId,
                        participantId)
                .stream()
                .findFirst());
    }

    @Override
    public boolean hasEnd(UUID attemptId) {
        return StoreGuard.call(
                "reading an end entry",
                () -> Boolean.TRUE.equals(jdbc.queryForObject(
                        "SELECT EXISTS (SELECT 1 FROM attempt_end WHERE attempt_id = ?)", Boolean.class, attemptId)));
    }

    @Override
    public Optional<AttemptRecord> latest(UUID participantId) {
        return StoreGuard.call("reading the latest attempt", () -> jdbc
                .query(
                        SELECT_RECORD
                                + " WHERE s.participant_id = ? AND e.result <> 'VOID'"
                                + " ORDER BY s.requested_at DESC, e.finished_at DESC LIMIT 1",
                        this::mapRecord,
                        participantId)
                .stream()
                .findFirst());
    }

    @Override
    public boolean checksPassedBefore(UUID participantId) {
        return StoreGuard.call(
                "reading earlier attempts",
                () -> Boolean.TRUE.equals(jdbc.queryForObject(
                        """
                SELECT EXISTS (
                    SELECT 1 FROM attempt_start s
                     WHERE s.participant_id = ? AND s.before_changes
                       AND NOT EXISTS (SELECT 1 FROM attempt_end e WHERE e.attempt_id = s.id AND e.result = 'VOID'))
                    OR EXISTS (SELECT 1 FROM forced_request r WHERE r.participant_id = ? AND r.state = 'CONFIRMED')
                """,
                        Boolean.class,
                        participantId,
                        participantId)));
    }

    @Override
    public List<Open> openAfter(UUID afterId, int limit, Instant startedBefore) {
        return StoreGuard.call(
                "reading open attempts",
                () -> jdbc.query(
                        """
                SELECT s.id, s.participant_id, s.requested_by, s.requested_at, s.reason, s.checks,
                       s.forced_request_id, s.forced_requested_by, s.forced_confirmed_by, s.forced_reason,
                       s.lock_token,
                       NOT EXISTS (SELECT 1 FROM participant_lock l
                                    WHERE l.participant_id = s.participant_id AND l.owner_token = s.lock_token
                                      AND l.expires_at > clock_timestamp()) AS lock_expired
                  FROM attempt_start s
                 WHERE NOT EXISTS (SELECT 1 FROM attempt_end e WHERE e.attempt_id = s.id)
                   AND s.id > ? AND s.requested_at < ?
                 ORDER BY s.id
                 LIMIT ?
                """,
                        (rs, n) -> new Open(mapStart(rs), rs.getBoolean("lock_expired")),
                        afterId == null ? new UUID(0L, 0L) : afterId,
                        Timestamp.from(startedBefore),
                        limit));
    }

    @Override
    public long count() {
        return StoreGuard.call(
                "counting attempts",
                () -> jdbc.queryForObject("SELECT count(*) FROM attempt_end WHERE result <> 'VOID'", Long.class));
    }

    private Start mapStart(ResultSet rs) throws SQLException {
        return new Start(
                rs.getObject("id", UUID.class),
                rs.getObject("participant_id", UUID.class),
                rs.getString("requested_by"),
                rs.getTimestamp("requested_at").toInstant(),
                rs.getString("reason"),
                JsonColumns.checks(rs.getString("checks")),
                forcedSummary(rs),
                rs.getObject("lock_token", UUID.class));
    }

    private static AttemptRecord.ForcedSummary forcedSummary(ResultSet rs) throws SQLException {
        UUID forcedId = rs.getObject("forced_request_id", UUID.class);
        if (forcedId == null) {
            return null;
        }
        return new AttemptRecord.ForcedSummary(
                forcedId,
                rs.getString("forced_requested_by"),
                rs.getString("forced_confirmed_by"),
                rs.getString("forced_reason"));
    }

    private AttemptRecord mapRecord(ResultSet rs, int row) throws SQLException {
        OffboardingResult result = OffboardingResult.valueOf(rs.getString("result"));
        String status = rs.getString("participant_status");
        String interruption = rs.getString("interruption_reason");
        List<UUID> disabled = JsonColumns.ids(rs.getString("disabled_user_ids"));
        return new AttemptRecord(
                rs.getObject("id", UUID.class),
                rs.getObject("participant_id", UUID.class),
                status == null ? null : ParticipantStatus.valueOf(status),
                rs.getString("requested_by"),
                rs.getTimestamp("requested_at").toInstant(),
                rs.getTimestamp("finished_at").toInstant(),
                rs.getString("reason"),
                result,
                JsonColumns.checks(rs.getString("checks")),
                rs.getInt("revoked_credentials"),
                rs.getInt("failed_revocations"),
                disabled.size(),
                disabled,
                rs.getInt("failed_accounts"),
                notification(result, rs.getString("outbox_state")),
                rs.getBoolean("recovered"),
                forcedSummary(rs),
                interruption == null ? null : InterruptionReason.valueOf(interruption));
    }

    /** The notice state is read from the outbox entry, not stored with the attempt (S4). */
    static NotificationState notification(OffboardingResult result, String outboxState) {
        if ("QUEUED".equals(outboxState)) {
            return NotificationState.QUEUED;
        }
        if ("SENT".equals(outboxState)) {
            return NotificationState.SENT;
        }
        boolean completed = result == OffboardingResult.COMPLETED || result == OffboardingResult.FORCED;
        return completed && outboxState == null ? NotificationState.NO_ADDRESS : NotificationState.NOT_APPLICABLE;
    }
}
