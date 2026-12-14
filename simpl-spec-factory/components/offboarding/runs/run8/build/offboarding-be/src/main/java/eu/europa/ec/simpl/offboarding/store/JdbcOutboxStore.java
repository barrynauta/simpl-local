package eu.europa.ec.simpl.offboarding.store;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;

/** The e-mail outbox in PostgreSQL. At most one QUEUED or SENT entry per participant (unique index, M6). */
@Repository
public class JdbcOutboxStore implements OutboxStore {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;

    public JdbcOutboxStore(JdbcTemplate jdbc, TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.tx = tx;
    }

    void hold(Held held, Instant at) {
        jdbc.update(
                "INSERT INTO email_outbox (event_id, attempt_id, participant_id, state, recipient, organization,"
                        + " correlation_id, traceparent, created_at) VALUES (?, ?, ?, 'HELD', ?, ?, ?, ?, ?)",
                held.eventId(),
                held.attemptId(),
                held.participantId(),
                held.recipient(),
                held.organization(),
                held.correlationId(),
                held.traceparent(),
                Timestamp.from(at));
    }

    void release(Release release) {
        if (release.release()) {
            jdbc.update(
                    "UPDATE email_outbox SET state = 'QUEUED', subject = ?, message = ?"
                            + " WHERE attempt_id = ? AND state = 'HELD'",
                    release.subject(),
                    release.message(),
                    release.attemptId());
        } else {
            jdbc.update(
                    "UPDATE email_outbox SET state = 'DROPPED', recipient = NULL, organization = NULL"
                            + " WHERE attempt_id = ? AND state = 'HELD'",
                    release.attemptId());
        }
    }

    @Override
    public String organizationOf(UUID attemptId) {
        return StoreGuard.call("reading the outbox", () -> jdbc
                .query(
                        "SELECT organization FROM email_outbox WHERE attempt_id = ?",
                        (rs, n) -> rs.getString(1),
                        attemptId)
                .stream()
                .findFirst()
                .orElse(null));
    }

    @Override
    public boolean heldFor(UUID attemptId) {
        return "HELD".equals(stateOf(attemptId));
    }

    @Override
    public String stateOf(UUID attemptId) {
        return StoreGuard.call(
                "reading the outbox", () -> jdbc
                        .query(
                                "SELECT state FROM email_outbox WHERE attempt_id = ?",
                                (rs, n) -> rs.getString(1),
                                attemptId)
                        .stream()
                        .findFirst()
                        .orElse(null));
    }

    @Override
    public int relay(int limit, Instant now, Predicate<Queued> publisher) {
        return StoreGuard.call(
                "relaying the outbox",
                () -> tx.execute(status -> {
                    List<Queued> claimed = jdbc.query(
                            """
                    SELECT event_id, attempt_id, recipient, subject, message, correlation_id, traceparent
                      FROM email_outbox WHERE state = 'QUEUED'
                     ORDER BY last_try_at NULLS FIRST, created_at
                     LIMIT ? FOR UPDATE SKIP LOCKED
                    """,
                            (rs, n) -> new Queued(
                                    rs.getObject(1, UUID.class),
                                    rs.getObject(2, UUID.class),
                                    rs.getString(3),
                                    rs.getString(4),
                                    rs.getString(5),
                                    rs.getString(6),
                                    rs.getString(7)),
                            limit);
                    int sent = 0;
                    for (Queued entry : claimed) {
                        if (publisher.test(entry)) {
                            markSent(entry.eventId(), now);
                            sent++;
                        } else {
                            jdbc.update(
                                    "UPDATE email_outbox SET last_try_at = ?, tries = tries + 1 WHERE event_id = ?",
                                    Timestamp.from(now),
                                    entry.eventId());
                        }
                    }
                    return sent;
                }));
    }

    /** Once SENT, the recipient and the body are deleted; the attempt id and the state stay (m24). */
    private void markSent(UUID eventId, Instant now) {
        jdbc.update(
                "UPDATE email_outbox SET state = 'SENT', sent_at = ?, last_try_at = ?, tries = tries + 1,"
                        + " recipient = NULL, organization = NULL, subject = NULL, message = NULL WHERE event_id = ?",
                Timestamp.from(now),
                Timestamp.from(now),
                eventId);
    }

    @Override
    public List<Queued> queued(int limit) {
        return StoreGuard.call(
                "reading the outbox",
                () -> jdbc.query(
                        "SELECT event_id, attempt_id, recipient, subject, message, correlation_id, traceparent"
                                + " FROM email_outbox WHERE state = 'QUEUED' ORDER BY created_at LIMIT ?",
                        (rs, n) -> new Queued(
                                rs.getObject(1, UUID.class),
                                rs.getObject(2, UUID.class),
                                rs.getString(3),
                                rs.getString(4),
                                rs.getString(5),
                                rs.getString(6),
                                rs.getString(7)),
                        limit));
    }
}
