package eu.simpl.contract.manager.store;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Inbound lifecycle message ids already applied, for idempotent receipt (D22, MSV-04). */
@Repository
public class LifecycleMessageRepository {

    private final JdbcClient jdbc;

    public LifecycleMessageRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean seen(UUID messageId) {
        return jdbc.sql("select count(*) from lifecycle_message where message_id = :id")
                        .param("id", messageId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    public void record(UUID messageId, String contractNegotiationId) {
        jdbc.sql("insert into lifecycle_message (message_id, contract_negotiation_id, received_at) values (:m, :c, :t)")
                .param("m", messageId)
                .param("c", contractNegotiationId)
                .param("t", Timestamp.from(Instant.now()))
                .update();
    }
}
