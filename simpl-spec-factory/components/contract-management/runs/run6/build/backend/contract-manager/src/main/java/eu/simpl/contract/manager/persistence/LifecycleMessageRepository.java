package eu.simpl.contract.manager.persistence;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Inbound lifecycle message ids already applied, so a repeat changes nothing (D22, MSV-04). */
@Repository
public class LifecycleMessageRepository {

    private final JdbcClient jdbc;

    public LifecycleMessageRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean seen(UUID messageId) {
        return jdbc.sql("SELECT count(*) FROM lifecycle_message WHERE message_id = ?")
                        .param(messageId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    public void record(UUID messageId, String negotiationId, Instant now) {
        jdbc.sql("INSERT INTO lifecycle_message (message_id, contract_negotiation_id, received_at) VALUES (?, ?, ?)")
                .params(messageId, negotiationId, Timestamp.from(now))
                .update();
    }
}
