package eu.simpl.offboarding.store;

import eu.simpl.offboarding.domain.Domain.ForcedOffboardingRequest;
import eu.simpl.offboarding.domain.Domain.NotificationState;
import eu.simpl.offboarding.domain.Domain.Offboarding;
import eu.simpl.offboarding.domain.Domain.RequestState;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

/** PostgreSQL store: append-only attempt entries, per-participant lock, e-mail outbox, forced requests (E104). */
@Repository
public class Store {
    private final JdbcClient db;
    private final ObjectMapper json;
    private final TransactionTemplate tx;

    public Store(JdbcClient db, ObjectMapper json, TransactionTemplate tx) {
        this.db = db;
        this.json = json;
        this.tx = tx;
    }

    public TransactionTemplate tx() {
        return tx;
    }

    // ---- lock (AD-16) ----

    /** Takes the lock when free or expired; returns false when another attempt holds it. */
    public boolean takeLock(UUID participantId, UUID token, Duration ttl) {
        Timestamp expires = Timestamp.from(Instant.now().plus(ttl));
        return db.sql("""
                INSERT INTO participant_lock (participant_id, owner_token, expires_at) VALUES (?, ?, ?)
                ON CONFLICT (participant_id) DO UPDATE SET owner_token = EXCLUDED.owner_token,
                       expires_at = EXCLUDED.expires_at
                WHERE participant_lock.expires_at < now()
                """).params(participantId, token, expires).update() == 1;
    }

    public boolean lockHeld(UUID participantId) {
        return db.sql("SELECT count(*) FROM participant_lock WHERE participant_id = ? AND expires_at >= now()")
                .param(participantId).query(Long.class).single() > 0;
    }

    /** Only the owner releases its lock (M6). */
    public void releaseLock(UUID participantId, UUID token) {
        db.sql("DELETE FROM participant_lock WHERE participant_id = ? AND owner_token = ?")
                .params(participantId, token).update();
    }

    // ---- attempt entries (AD-12, AD-24) ----

    public void insertEntry(UUID offboardingId, UUID participantId, String kind, String result, UUID lockToken,
                            Object record) {
        db.sql("""
                INSERT INTO offboarding_entry (offboarding_id, participant_id, kind, result, lock_token, record)
                VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb))
                """).params(offboardingId, participantId, kind, result, lockToken, json.writeValueAsString(record))
                .update();
    }

    public Optional<Offboarding> findEnded(UUID participantId, UUID offboardingId) {
        return db.sql("SELECT record::text FROM offboarding_entry WHERE offboarding_id = ? AND participant_id = ? "
                        + "AND kind = 'END'")
                .params(offboardingId, participantId).query(String.class).optional()
                .map(s -> json.readValue(s, Offboarding.class))
                .map(o -> o.withNotification(notificationOf(o)));
    }

    /** The latest ended attempt of a participant. */
    public Optional<Offboarding> latestEnded(UUID participantId) {
        return db.sql("SELECT record::text FROM offboarding_entry WHERE participant_id = ? AND kind = 'END' "
                        + "ORDER BY seq DESC LIMIT 1")
                .param(participantId).query(String.class).optional().map(s -> json.readValue(s, Offboarding.class));
    }

    /** A recorded attempt that passed its checks (or was forced) exists: a repeat may skip the checks (AD-04). */
    public boolean hasPassedAttempt(UUID participantId) {
        Long n = db.sql("""
                SELECT count(*) FROM offboarding_entry e WHERE e.participant_id = ?
                  AND ((e.kind = 'END' AND e.result IN ('COMPLETED', 'FORCED', 'INTERRUPTED'))
                    OR (e.kind = 'START' AND NOT EXISTS (SELECT 1 FROM offboarding_entry v
                         WHERE v.offboarding_id = e.offboarding_id AND v.kind = 'VOID')))
                """).param(participantId).query(Long.class).single();
        return n > 0;
    }

    public record OpenStart(UUID offboardingId, UUID participantId, String record) {
    }

    /** Start entries without end or void entry whose lock is gone or expired (AD-24). */
    public List<OpenStart> openStartsWithoutLock(int limit) {
        return db.sql("""
                SELECT s.offboarding_id, s.participant_id, s.record::text FROM offboarding_entry s
                WHERE s.kind = 'START'
                  AND NOT EXISTS (SELECT 1 FROM offboarding_entry x WHERE x.offboarding_id = s.offboarding_id
                                  AND x.kind IN ('END', 'VOID'))
                  AND NOT EXISTS (SELECT 1 FROM participant_lock l WHERE l.participant_id = s.participant_id
                                  AND l.owner_token = s.lock_token AND l.expires_at >= now())
                ORDER BY s.seq LIMIT ?
                """).param(limit)
                .query((rs, i) -> new OpenStart(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class),
                        rs.getString(3))).list();
    }

    public <T> T readRecord(String record, Class<T> type) {
        return json.readValue(record, type);
    }

    // ---- outbox (AD-13) ----

    public void holdEmail(UUID offboardingId, UUID participantId, String recipient, String organization) {
        db.sql("INSERT INTO email_outbox (offboarding_id, participant_id, state, recipient, organization) "
                        + "VALUES (?, ?, 'HELD', ?, ?)")
                .params(offboardingId, participantId, recipient, organization).update();
    }

    public record HeldEmail(String recipient, String organization) {
    }

    public Optional<HeldEmail> heldEmail(UUID offboardingId) {
        return db.sql("SELECT recipient, organization FROM email_outbox WHERE offboarding_id = ? AND state = 'HELD'")
                .param(offboardingId).query((rs, i) -> new HeldEmail(rs.getString(1), rs.getString(2))).optional();
    }

    public void releaseEmail(UUID offboardingId, String subject, String body) {
        db.sql("UPDATE email_outbox SET state = 'QUEUED', subject = ?, body = ?, updated_at = now() "
                + "WHERE offboarding_id = ? AND state = 'HELD'").params(subject, body, offboardingId).update();
    }

    public void dropEmail(UUID offboardingId) {
        db.sql("DELETE FROM email_outbox WHERE offboarding_id = ? AND state = 'HELD'").param(offboardingId).update();
    }

    public record QueuedEmail(UUID offboardingId, UUID participantId, String recipient, String subject,
                              String body) {
    }

    public List<QueuedEmail> queuedEmails(int limit) {
        return db.sql("SELECT offboarding_id, participant_id, recipient, subject, body FROM email_outbox "
                        + "WHERE state = 'QUEUED' ORDER BY created_at LIMIT ?").param(limit)
                .query((rs, i) -> new QueuedEmail(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class),
                        rs.getString(3), rs.getString(4), rs.getString(5))).list();
    }

    /** SENT: recipient and body are dropped, only the attempt id and the state stay (m24). */
    public void markSent(UUID offboardingId) {
        db.sql("UPDATE email_outbox SET state = 'SENT', recipient = NULL, organization = NULL, subject = NULL, "
                + "body = NULL, updated_at = now() WHERE offboarding_id = ?").param(offboardingId).update();
    }

    NotificationState notificationOf(Offboarding o) {
        if (o.notification() != NotificationState.QUEUED) {
            return o.notification();
        }
        return db.sql("SELECT state FROM email_outbox WHERE offboarding_id = ?").param(o.id()).query(String.class)
                .optional().map(s -> "SENT".equals(s) ? NotificationState.SENT : NotificationState.QUEUED)
                .orElse(NotificationState.QUEUED);
    }

    // ---- forced requests (AD-20) ----

    public void insertRequest(ForcedOffboardingRequest r) {
        db.sql("""
                INSERT INTO forced_request (id, participant_id, state, reason, based_on_offboarding_id, requested_by,
                    requested_at, expires_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """).params(r.id(), r.participantId(), r.state().name(), r.reason(), r.basedOnOffboardingId(),
                r.requestedBy(), Timestamp.from(r.requestedAt()), Timestamp.from(r.expiresAt())).update();
    }

    public Optional<ForcedOffboardingRequest> findRequest(UUID participantId, UUID requestId) {
        return db.sql("SELECT * FROM forced_request WHERE id = ? AND participant_id = ?")
                .params(requestId, participantId).query(Store::mapRequest).optional();
    }

    public List<ForcedOffboardingRequest> listRequests(UUID participantId) {
        return db.sql("SELECT * FROM forced_request WHERE participant_id = ? ORDER BY requested_at DESC LIMIT 100")
                .param(participantId).query(Store::mapRequest).list();
    }

    public boolean hasPending(UUID participantId) {
        return db.sql("SELECT count(*) FROM forced_request WHERE participant_id = ? AND state = 'PENDING'")
                .param(participantId).query(Long.class).single() > 0;
    }

    /** Sets PENDING requests past expiresAt to EXPIRED (D112); returns how many. */
    public int expireRequests(UUID participantIdOrNull) {
        if (participantIdOrNull == null) {
            return db.sql("UPDATE forced_request SET state = 'EXPIRED' WHERE state = 'PENDING' "
                    + "AND expires_at <= now()").update();
        }
        return db.sql("UPDATE forced_request SET state = 'EXPIRED' WHERE state = 'PENDING' AND expires_at <= now() "
                + "AND participant_id = ?").param(participantIdOrNull).update();
    }

    /** Moves a PENDING request on; false when it was no longer PENDING. */
    public boolean updateRequestState(UUID requestId, RequestState to, String confirmedBy, UUID offboardingId,
                                      String cancelledBy) {
        return db.sql("UPDATE forced_request SET state = ?, confirmed_by = COALESCE(?, confirmed_by), "
                        + "offboarding_id = COALESCE(?, offboarding_id), cancelled_by = COALESCE(?, cancelled_by) "
                        + "WHERE id = ? AND state = 'PENDING' AND (? <> 'CONFIRMED' OR expires_at > now())")
                .params(to.name(), confirmedBy, offboardingId, cancelledBy, requestId, to.name()).update() == 1;
    }

    private static ForcedOffboardingRequest mapRequest(ResultSet rs, int i) throws SQLException {
        return new ForcedOffboardingRequest(rs.getObject("id", UUID.class), rs.getObject("participant_id", UUID.class),
                RequestState.valueOf(rs.getString("state")), rs.getString("reason"),
                rs.getObject("based_on_offboarding_id", UUID.class), rs.getString("requested_by"),
                rs.getTimestamp("requested_at").toInstant(), rs.getTimestamp("expires_at").toInstant(),
                rs.getString("confirmed_by"), rs.getObject("offboarding_id", UUID.class),
                rs.getString("cancelled_by"));
    }
}
