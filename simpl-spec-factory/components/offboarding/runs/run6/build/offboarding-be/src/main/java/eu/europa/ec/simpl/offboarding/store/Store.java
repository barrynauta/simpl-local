package eu.europa.ec.simpl.offboarding.store;

import eu.europa.ec.simpl.offboarding.domain.Model.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Model.Counts;
import eu.europa.ec.simpl.offboarding.domain.Model.RequestState;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * The service's own store (PostgreSQL, E104): append-only attempt entries (AD-24), forced requests, the
 * per-participant lock (AD-16, C19) and the e-mail outbox (AD-13).
 */
@Repository
public class Store {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final JdbcClient db;
    private final TransactionTemplate tx;

    public Store(JdbcClient db, TransactionTemplate tx) {
        this.db = db;
        this.tx = tx;
    }

    public record Start(
            UUID id,
            String participantId,
            String requestedBy,
            Instant requestedAt,
            String reason,
            List<CheckOutcome> checks,
            boolean checksPassed,
            UUID forcedRequestId,
            String forcedRequestedBy,
            String forcedConfirmedBy) {}

    public record End(
            UUID attemptId,
            String participantId,
            boolean isVoid,
            String result,
            String participantStatus,
            Instant finishedAt,
            Counts counts,
            boolean recovered,
            String interruptionReason) {}

    public record Attempt(Start start, End end, String outboxState) {}

    public record ForcedRow(
            UUID id,
            String participantId,
            RequestState state,
            String reason,
            UUID basedOnOffboardingId,
            String requestedBy,
            Instant requestedAt,
            Instant expiresAt,
            String confirmedBy,
            UUID offboardingId,
            String cancelledBy) {}

    public record OutboxRow(
            UUID id,
            UUID attemptId,
            String participantId,
            String recipient,
            String subject,
            String body,
            String correlationId,
            String traceparent) {}

    public record OpenAttempt(Start start, String recipient, String organization) {}

    static OffsetDateTime odt(Instant i) {
        return i == null ? null : i.atOffset(ZoneOffset.UTC);
    }

    static Instant inst(ResultSet rs, String col) throws SQLException {
        OffsetDateTime o = rs.getObject(col, OffsetDateTime.class);
        return o == null ? null : o.toInstant();
    }

    static String json(Object o) {
        return JSON.writeValueAsString(o);
    }

    // ---------------------------------------------------------------- lock

    /** Takes the lock of a participant, or answers false while another owner holds an unexpired one. */
    public boolean lock(String participantId, UUID owner, Duration ttl) {
        return db.sql(
                        """
                        INSERT INTO participant_lock (participant_id, owner_token, expires_at)
                        VALUES (:p::uuid, :o, clock_timestamp() + make_interval(secs => :s))
                        ON CONFLICT (participant_id) DO UPDATE
                          SET owner_token = EXCLUDED.owner_token, expires_at = EXCLUDED.expires_at
                          WHERE participant_lock.expires_at < clock_timestamp()
                        RETURNING owner_token""")
                .param("p", participantId)
                .param("o", owner)
                .param("s", ttl.toMillis() / 1000.0)
                .query(UUID.class)
                .optional()
                .isPresent();
    }

    public void unlock(String participantId, UUID owner) {
        db.sql("DELETE FROM participant_lock WHERE participant_id = :p::uuid AND owner_token = :o")
                .param("p", participantId)
                .param("o", owner)
                .update();
    }

    public boolean locked(String participantId) {
        return db.sql(
                                "SELECT count(*) FROM participant_lock WHERE participant_id = :p::uuid AND expires_at >= clock_timestamp()")
                        .param("p", participantId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    // ---------------------------------------------------------------- attempts

    private void insertStart(Start s, Duration lockTtl) {
        db.sql(
                        """
                        INSERT INTO attempt_start (id, participant_id, requested_by, requested_at, reason, checks,
                          checks_passed, forced_request_id, forced_requested_by, forced_confirmed_by, lock_expires_at)
                        VALUES (:id, :p::uuid, :by, :at, :reason, :checks::jsonb, :passed, :fid, :fby, :fconf,
                          clock_timestamp() + make_interval(secs => :ttl))""")
                .param("id", s.id())
                .param("p", s.participantId())
                .param("by", s.requestedBy())
                .param("at", odt(s.requestedAt()))
                .param("reason", s.reason())
                .param("checks", json(s.checks()))
                .param("passed", s.checksPassed())
                .param("fid", s.forcedRequestId())
                .param("fby", s.forcedRequestedBy())
                .param("fconf", s.forcedConfirmedBy())
                .param("ttl", lockTtl.toMillis() / 1000.0)
                .update();
    }

    private void insertEnd(End e) {
        db.sql(
                        """
                        INSERT INTO attempt_end (attempt_id, participant_id, void, result, participant_status, finished_at,
                          revoked_credentials, failed_revocations, disabled_accounts, disabled_user_ids, failed_accounts,
                          recovered, interruption_reason)
                        VALUES (:id, :p::uuid, :void, :result, :ps, :fin, :rev, :frev, :dis, :ids::jsonb, :facc, :rec, :ir)""")
                .param("id", e.attemptId())
                .param("p", e.participantId())
                .param("void", e.isVoid())
                .param("result", e.result())
                .param("ps", e.participantStatus())
                .param("fin", odt(e.finishedAt()))
                .param("rev", e.counts().revokedCredentials())
                .param("frev", e.counts().failedRevocations())
                .param("dis", e.counts().disabledAccounts())
                .param("ids", json(e.counts().disabledUserIds()))
                .param("facc", e.counts().failedAccounts())
                .param("rec", e.recovered())
                .param("ir", e.interruptionReason())
                .update();
    }

    /** A STOPPED attempt is written in one go (M5); a forced request it confirms becomes CONFIRMED with it. */
    public void writeStopped(Start s, End e, Duration lockTtl, UUID confirmRequest, String confirmedBy) {
        tx.executeWithoutResult(t -> {
            insertStart(s, lockTtl);
            insertEnd(e);
            if (confirmRequest != null) {
                confirm(confirmRequest, confirmedBy, s.id());
            }
        });
    }

    /** The start entry before any change, with the held outbox entry (AD-24, M5). */
    public void writeStart(
            Start s,
            Duration lockTtl,
            String recipient,
            String organization,
            String correlationId,
            String traceparent,
            UUID confirmRequest,
            String confirmedBy) {
        tx.executeWithoutResult(t -> {
            insertStart(s, lockTtl);
            if (recipient != null) {
                db.sql(
                                """
                                INSERT INTO outbox (id, attempt_id, participant_id, state, recipient, organization,
                                  correlation_id, traceparent)
                                VALUES (:id, :a, :p::uuid, 'HELD', :r, :o, :c, :t)""")
                        .param("id", UUID.randomUUID())
                        .param("a", s.id())
                        .param("p", s.participantId())
                        .param("r", recipient)
                        .param("o", organization)
                        .param("c", correlationId)
                        .param("t", traceparent)
                        .update();
            }
            if (confirmRequest != null) {
                confirm(confirmRequest, confirmedBy, s.id());
            }
        });
    }

    /** Writes the end entry; for COMPLETED or FORCED the held e-mail is released in the same transaction. */
    public void writeEnd(End e, String subject, String body) {
        tx.executeWithoutResult(t -> {
            insertEnd(e);
            boolean completed = !e.isVoid() && ("COMPLETED".equals(e.result()) || "FORCED".equals(e.result()));
            if (completed) {
                db.sql(
                                "UPDATE outbox SET state = 'QUEUED', subject = :s, body = :b WHERE attempt_id = :a AND state = 'HELD'")
                        .param("s", subject)
                        .param("b", body)
                        .param("a", e.attemptId())
                        .update();
            } else {
                db.sql("UPDATE outbox SET state = 'DISCARDED', recipient = NULL, organization = NULL"
                                + " WHERE attempt_id = :a AND state = 'HELD'")
                        .param("a", e.attemptId())
                        .update();
            }
        });
    }

    public Optional<Attempt> attempt(UUID id) {
        return db.sql(
                        """
                        SELECT s.*, e.void, e.result, e.participant_status, e.finished_at, e.revoked_credentials,
                          e.failed_revocations, e.disabled_accounts, e.disabled_user_ids, e.failed_accounts, e.recovered,
                          e.interruption_reason, o.state AS outbox_state
                        FROM attempt_start s JOIN attempt_end e ON e.attempt_id = s.id
                        LEFT JOIN outbox o ON o.attempt_id = s.id
                        WHERE s.id = :id AND NOT e.void""")
                .param("id", id)
                .query((rs, n) -> new Attempt(start(rs), end(rs), rs.getString("outbox_state")))
                .optional();
    }

    private static Start start(ResultSet rs) throws SQLException {
        String fid = rs.getString("forced_request_id");
        return new Start(
                rs.getObject("id", UUID.class),
                rs.getString("participant_id"),
                rs.getString("requested_by"),
                inst(rs, "requested_at"),
                rs.getString("reason"),
                JSON.readValue(rs.getString("checks"), new TypeReference<List<CheckOutcome>>() {}),
                rs.getBoolean("checks_passed"),
                fid == null ? null : UUID.fromString(fid),
                rs.getString("forced_requested_by"),
                rs.getString("forced_confirmed_by"));
    }

    private static End end(ResultSet rs) throws SQLException {
        List<String> ids = JSON.readValue(rs.getString("disabled_user_ids"), new TypeReference<List<String>>() {});
        return new End(
                rs.getObject("id", UUID.class),
                rs.getString("participant_id"),
                rs.getBoolean("void"),
                rs.getString("result"),
                rs.getString("participant_status"),
                inst(rs, "finished_at"),
                new Counts(
                        rs.getInt("revoked_credentials"),
                        rs.getInt("failed_revocations"),
                        rs.getInt("disabled_accounts"),
                        ids,
                        rs.getInt("failed_accounts")),
                rs.getBoolean("recovered"),
                rs.getString("interruption_reason"));
    }

    /** A recorded attempt of P passed its checks, or a forced request for P was confirmed (AD-04, m22). */
    public boolean mayRepeatWithoutChecks(String participantId) {
        return db.sql(
                                """
                                SELECT (SELECT count(*) FROM attempt_start s LEFT JOIN attempt_end e ON e.attempt_id = s.id
                                         WHERE s.participant_id = :p::uuid AND s.checks_passed AND (e.void IS NULL OR NOT e.void))
                                     + (SELECT count(*) FROM forced_request
                                         WHERE participant_id = :p::uuid AND state = 'CONFIRMED')""")
                        .param("p", participantId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    /** The latest ended attempt of P (not void), for the forced request rule F2. */
    public Optional<Attempt> latestAttempt(String participantId) {
        return db.sql(
                        """
                        SELECT s.*, e.void, e.result, e.participant_status, e.finished_at, e.revoked_credentials,
                          e.failed_revocations, e.disabled_accounts, e.disabled_user_ids, e.failed_accounts, e.recovered,
                          e.interruption_reason, NULL AS outbox_state
                        FROM attempt_start s JOIN attempt_end e ON e.attempt_id = s.id
                        WHERE s.participant_id = :p::uuid AND NOT e.void
                        ORDER BY s.requested_at DESC, e.finished_at DESC LIMIT 1""")
                .param("p", participantId)
                .query((rs, n) -> new Attempt(start(rs), end(rs), null))
                .optional();
    }

    /** Attempts without an end entry whose lock has expired (AD-24 recovery), the first page. */
    public List<OpenAttempt> openAttempts(int limit) {
        return openAttempts(null, limit);
    }

    /**
     * The next page of open attempts after {@code after} (by requested time, then id). The recovery job reads every
     * page in one round, so attempts whose status cannot be read never hold back newer ones (REG-005).
     */
    public List<OpenAttempt> openAttempts(Start after, int limit) {
        return db.sql(
                        """
                        SELECT s.*, o.recipient, o.organization FROM attempt_start s
                        LEFT JOIN attempt_end e ON e.attempt_id = s.id
                        LEFT JOIN outbox o ON o.attempt_id = s.id
                        WHERE e.attempt_id IS NULL AND s.lock_expires_at < clock_timestamp()
                          AND (CAST(:t AS timestamptz) IS NULL OR (s.requested_at, s.id) > (CAST(:t AS timestamptz), CAST(:i AS uuid)))
                        ORDER BY s.requested_at, s.id LIMIT :l""")
                .param("t", after == null ? null : odt(after.requestedAt()))
                .param("i", after == null ? null : after.id())
                .param("l", limit)
                .query((rs, n) -> new OpenAttempt(start(rs), rs.getString("recipient"), rs.getString("organization")))
                .list();
    }

    public boolean ended(UUID attemptId) {
        return db.sql("SELECT count(*) FROM attempt_end WHERE attempt_id = :a")
                        .param("a", attemptId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    public void probe() {
        db.sql("SELECT 1").query(Integer.class).single();
    }

    // ---------------------------------------------------------------- forced requests

    private static ForcedRow forced(ResultSet rs) throws SQLException {
        String oid = rs.getString("offboarding_id");
        return new ForcedRow(
                rs.getObject("id", UUID.class),
                rs.getString("participant_id"),
                RequestState.valueOf(rs.getString("state")),
                rs.getString("reason"),
                rs.getObject("based_on_offboarding_id", UUID.class),
                rs.getString("requested_by"),
                inst(rs, "requested_at"),
                inst(rs, "expires_at"),
                rs.getString("confirmed_by"),
                oid == null ? null : UUID.fromString(oid),
                rs.getString("cancelled_by"));
    }

    public void insertForced(ForcedRow f) {
        db.sql(
                        """
                        INSERT INTO forced_request (id, participant_id, state, reason, based_on_offboarding_id,
                          requested_by, requested_at, expires_at)
                        VALUES (:id, :p::uuid, 'PENDING', :r, :b, :by, :at, :exp)""")
                .param("id", f.id())
                .param("p", f.participantId())
                .param("r", f.reason())
                .param("b", f.basedOnOffboardingId())
                .param("by", f.requestedBy())
                .param("at", odt(f.requestedAt()))
                .param("exp", odt(f.expiresAt()))
                .update();
    }

    public Optional<ForcedRow> forced(String participantId, UUID id) {
        return db.sql("SELECT * FROM forced_request WHERE id = :id AND participant_id = :p::uuid")
                .param("id", id)
                .param("p", participantId)
                .query((rs, n) -> forced(rs))
                .optional();
    }

    public List<ForcedRow> forcedOf(String participantId) {
        return db.sql(
                        "SELECT * FROM forced_request WHERE participant_id = :p::uuid ORDER BY requested_at DESC, id LIMIT 100")
                .param("p", participantId)
                .query((rs, n) -> forced(rs))
                .list();
    }

    public boolean hasPending(String participantId, Instant now) {
        return db.sql(
                                "SELECT count(*) FROM forced_request WHERE participant_id = :p::uuid AND state = 'PENDING' AND expires_at > :now")
                        .param("p", participantId)
                        .param("now", odt(now))
                        .query(Long.class)
                        .single()
                > 0;
    }

    /** Sets PENDING requests of P past their expiry to EXPIRED, so a new one can be made. */
    public int expire(Instant now, String participantId) {
        if (participantId == null) {
            return db.sql("UPDATE forced_request SET state = 'EXPIRED', updated_at = clock_timestamp()"
                            + " WHERE state = 'PENDING' AND expires_at <= :now")
                    .param("now", odt(now))
                    .update();
        }
        return db.sql("UPDATE forced_request SET state = 'EXPIRED', updated_at = clock_timestamp()"
                        + " WHERE state = 'PENDING' AND expires_at <= :now AND participant_id = :p::uuid")
                .param("now", odt(now))
                .param("p", participantId)
                .update();
    }

    public boolean cancel(UUID id, String by, Instant now) {
        return db.sql(
                                "UPDATE forced_request SET state = 'CANCELLED', cancelled_by = :by, updated_at = clock_timestamp()"
                                        + " WHERE id = :id AND state = 'PENDING' AND expires_at > :now")
                        .param("id", id)
                        .param("by", by)
                        .param("now", odt(now))
                        .update()
                == 1;
    }

    private void confirm(UUID id, String by, UUID attemptId) {
        int n = db.sql("UPDATE forced_request SET state = 'CONFIRMED', confirmed_by = :by, offboarding_id = :a,"
                        + " updated_at = clock_timestamp() WHERE id = :id AND state = 'PENDING'")
                .param("id", id)
                .param("by", by)
                .param("a", attemptId)
                .update();
        if (n != 1) {
            throw new IllegalStateException("request no longer pending");
        }
    }

    // ---------------------------------------------------------------- outbox

    public List<OutboxRow> claimQueued(int limit) {
        return db.sql("SELECT * FROM outbox WHERE state = 'QUEUED' ORDER BY created_at LIMIT :l FOR UPDATE SKIP LOCKED")
                .param("l", limit)
                .query((rs, n) -> new OutboxRow(
                        rs.getObject("id", UUID.class),
                        rs.getObject("attempt_id", UUID.class),
                        rs.getString("participant_id"),
                        rs.getString("recipient"),
                        rs.getString("subject"),
                        rs.getString("body"),
                        rs.getString("correlation_id"),
                        rs.getString("traceparent")))
                .list();
    }

    public void markSent(UUID id) {
        db.sql("UPDATE outbox SET state = 'SENT', recipient = NULL, organization = NULL, subject = NULL, body = NULL,"
                        + " sent_at = clock_timestamp() WHERE id = :id")
                .param("id", id)
                .update();
    }

    public TransactionTemplate tx() {
        return tx;
    }
}
