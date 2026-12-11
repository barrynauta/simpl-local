package eu.europa.ec.simpl.offboarding.store;

import static eu.europa.ec.simpl.offboarding.store.Sql.ts;

import eu.europa.ec.simpl.offboarding.service.Stores;
import java.time.Instant;
import org.springframework.jdbc.core.simple.JdbcClient;

/** The retention purge through the role offboarding_retention, which may only run purge_attempts (D123). */
public class JdbcRetention implements Stores.Retention {
    private final JdbcClient jdbc;

    public JdbcRetention(JdbcClient retentionJdbc) {
        this.jdbc = retentionJdbc;
    }

    @Override
    public int purge(Instant cutoff) {
        return jdbc.sql("select purge_attempts(:cutoff)")
                .param("cutoff", ts(cutoff))
                .query(Integer.class)
                .single();
    }
}
