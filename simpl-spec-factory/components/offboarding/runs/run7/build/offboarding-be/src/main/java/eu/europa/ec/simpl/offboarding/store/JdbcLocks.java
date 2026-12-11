package eu.europa.ec.simpl.offboarding.store;

import eu.europa.ec.simpl.offboarding.service.Stores;
import java.time.Duration;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/** The per-participant lock in the shared store; the database clock decides expiry (C19). */
public class JdbcLocks implements Stores.Locks {
    private final JdbcClient jdbc;

    public JdbcLocks(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean tryAcquire(UUID participantId, UUID owner, Duration ttl) {
        return jdbc.sql(
                        """
                insert into participant_lock (participant_id, owner_token, expires_at)
                values (:pid, :owner, now() + make_interval(secs => :ttl))
                on conflict (participant_id) do update
                   set owner_token = excluded.owner_token, expires_at = excluded.expires_at
                 where participant_lock.expires_at <= now()
                returning owner_token
                """)
                .param("pid", participantId)
                .param("owner", owner)
                .param("ttl", ttl.toMillis() / 1000.0)
                .query(UUID.class)
                .optional()
                .isPresent();
    }

    @Override
    public void release(UUID participantId, UUID owner) {
        jdbc.sql("delete from participant_lock where participant_id = :pid and owner_token = :owner")
                .param("pid", participantId)
                .param("owner", owner)
                .update();
    }

    @Override
    public boolean isHeld(UUID participantId) {
        return jdbc.sql(
                        "select exists (select 1 from participant_lock where participant_id = :pid and expires_at > now())")
                .param("pid", participantId)
                .query(Boolean.class)
                .single();
    }
}
