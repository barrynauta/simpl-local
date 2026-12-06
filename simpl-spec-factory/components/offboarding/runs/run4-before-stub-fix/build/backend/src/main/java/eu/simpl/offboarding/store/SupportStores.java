package eu.simpl.offboarding.store;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The per-participant lock (AD-16, C19) and the e-mail outbox (AD-13, C13, m24). */
@Repository
public class SupportStores {

    private final JdbcClient jdbc;

    public SupportStores(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Takes the lock when it is free or expired; the owner token lets only its owner release it (M6). */
    public boolean tryLock(UUID participantId, UUID owner, Duration ttl) {
        List<UUID> got = jdbc.sql("""
                INSERT INTO offboarding_lock (participant_id, owner, expires_at)
                VALUES (?, ?, now() + make_interval(secs => ?))
                ON CONFLICT (participant_id) DO UPDATE SET owner = EXCLUDED.owner, expires_at = EXCLUDED.expires_at
                 WHERE offboarding_lock.expires_at < now()
                RETURNING owner""")
                .params(participantId, owner, ttl.toSeconds()).query(UUID.class).list();
        return got.size() == 1 && owner.equals(got.get(0));
    }

    public void unlock(UUID participantId, UUID owner) {
        jdbc.sql("DELETE FROM offboarding_lock WHERE participant_id = ? AND owner = ?").params(participantId, owner).update();
    }

    public boolean lockHeld(UUID participantId) {
        Integer n = jdbc.sql("SELECT count(*) FROM offboarding_lock WHERE participant_id = ? AND expires_at >= now()")
                .params(participantId).query(Integer.class).single();
        return n != null && n > 0;
    }

    /** The held outbox entry written with the start entry. */
    public void insertHeld(UUID offboardingId, UUID participantId, String organization, String recipient,
                           String correlationId, String traceparent) {
        jdbc.sql("""
                INSERT INTO outbox (offboarding_id, participant_id, event_id, state, organization, recipient, correlation_id, traceparent)
                VALUES (?, ?, ?, 'HELD', ?, ?, ?, ?)""")
                .params(offboardingId, participantId, UUID.randomUUID(), organization, recipient, correlationId, traceparent)
                .update();
    }

    /** The held entry, for rendering at release. */
    public record Held(String organization, String recipient) {
    }

    public Optional<Held> held(UUID offboardingId) {
        return jdbc.sql("SELECT organization, recipient FROM outbox WHERE offboarding_id = ? AND state = 'HELD'")
                .params(offboardingId).query((rs, i) -> new Held(rs.getString(1), rs.getString(2))).optional();
    }

    /** Releases the e-mail (QUEUED) or records that there is no address (NO_ADDRESS, C12). */
    public void release(UUID offboardingId, String subject, String body) {
        if (subject == null) {
            jdbc.sql("UPDATE outbox SET state = 'NO_ADDRESS', recipient = NULL WHERE offboarding_id = ? AND state = 'HELD'")
                    .params(offboardingId).update();
        } else {
            jdbc.sql("UPDATE outbox SET state = 'QUEUED', subject = ?, body = ? WHERE offboarding_id = ? AND state = 'HELD'")
                    .params(subject, body, offboardingId).update();
        }
    }

    /** Drops the held entry of an attempt that did not complete. */
    public void drop(UUID offboardingId) {
        jdbc.sql("UPDATE outbox SET state = 'DROPPED', recipient = NULL, organization = NULL WHERE offboarding_id = ? AND state = 'HELD'")
                .params(offboardingId).update();
    }

    /** One queued e-mail. */
    public record Queued(UUID offboardingId, UUID participantId, UUID eventId, String recipient, String subject,
                         String body, String correlationId, String traceparent) {
    }

    /** Claims queued entries; other instances skip them (D140). Must run in a transaction. */
    public List<Queued> claimQueued(int limit) {
        return jdbc.sql("""
                SELECT offboarding_id, participant_id, event_id, recipient, subject, body, correlation_id, traceparent
                  FROM outbox WHERE state = 'QUEUED' ORDER BY created_at LIMIT ? FOR UPDATE SKIP LOCKED""")
                .params(limit)
                .query((rs, i) -> new Queued(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getObject(3, UUID.class),
                        rs.getString(4), rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8)))
                .list();
    }

    /** SENT: the recipient and the body are deleted, the state and the attempt id are kept (m24). */
    public void markSent(UUID offboardingId, Instant at) {
        jdbc.sql("""
                UPDATE outbox SET state = 'SENT', recipient = NULL, subject = NULL, body = NULL, organization = NULL, sent_at = ?
                 WHERE offboarding_id = ? AND state = 'QUEUED'""")
                .params(Timestamp.from(at), offboardingId).update();
    }

    /** Job lock for one run (D140). Must run in a transaction. */
    public boolean tryJobLock(long key) {
        Boolean got = jdbc.sql("SELECT pg_try_advisory_xact_lock(?)").params(key).query(Boolean.class).single();
        return Boolean.TRUE.equals(got);
    }
}
