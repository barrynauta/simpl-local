package eu.europa.ec.simpl.offboarding.store;

import java.sql.Timestamp;
import java.time.Instant;
import org.springframework.jdbc.core.JdbcTemplate;

/** Audit retention through the purge function, called with the separate retention role (D123). */
public class RetentionStore {

    private final JdbcTemplate retentionJdbc;

    public RetentionStore(JdbcTemplate retentionJdbc) {
        this.retentionJdbc = retentionJdbc;
    }

    /** Deletes attempt entries older than the cutoff; returns how many attempts were purged. */
    public int purge(Instant cutoff) {
        Integer purged = StoreGuard.call(
                "purging old attempts",
                () -> retentionJdbc.queryForObject("SELECT purge_attempts(?)", Integer.class, Timestamp.from(cutoff)));
        return purged == null ? 0 : purged;
    }
}
