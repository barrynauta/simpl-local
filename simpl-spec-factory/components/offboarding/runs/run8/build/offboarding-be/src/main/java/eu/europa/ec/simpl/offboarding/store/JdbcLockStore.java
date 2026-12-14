package eu.europa.ec.simpl.offboarding.store;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** The per-participant lock as a row with an owner token and an expiry in database time (C19). */
@Repository
public class JdbcLockStore implements LockStore {

    private final JdbcTemplate jdbc;

    public JdbcLockStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<UUID> tryAcquire(UUID participantId, Duration ttl) {
        UUID token = UUID.randomUUID();
        List<UUID> taken = StoreGuard.call(
                "taking the participant lock",
                () -> jdbc.query(
                        """
                INSERT INTO participant_lock (participant_id, owner_token, expires_at)
                VALUES (?, ?, clock_timestamp() + make_interval(secs => ?))
                ON CONFLICT (participant_id) DO UPDATE
                   SET owner_token = EXCLUDED.owner_token, expires_at = EXCLUDED.expires_at
                 WHERE participant_lock.expires_at <= clock_timestamp()
                RETURNING owner_token
                """,
                        (rs, n) -> rs.getObject(1, UUID.class),
                        participantId,
                        token,
                        ttl.toMillis() / 1000.0));
        return taken.isEmpty() ? Optional.empty() : Optional.of(taken.get(0));
    }

    @Override
    public void release(UUID participantId, UUID token) {
        StoreGuard.run(
                "releasing the participant lock",
                () -> jdbc.update(
                        "DELETE FROM participant_lock WHERE participant_id = ? AND owner_token = ?",
                        participantId,
                        token));
    }

    @Override
    public boolean isHeld(UUID participantId) {
        return StoreGuard.call(
                "reading the participant lock",
                () -> Boolean.TRUE.equals(jdbc.queryForObject(
                        "SELECT EXISTS (SELECT 1 FROM participant_lock WHERE participant_id = ?"
                                + " AND expires_at > clock_timestamp())",
                        Boolean.class,
                        participantId)));
    }
}
