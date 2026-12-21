package eu.simpl.contract.manager.store;

import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Inbound lifecycle message ids, for idempotent receipt (MSV-04, D22). */
@Repository
public class MessageStore {

    private final JdbcClient jdbc;

    public MessageStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean seen(UUID messageId) {
        return jdbc.sql("SELECT count(*) FROM processed_message WHERE message_id = ?")
                        .param(messageId)
                        .query(Long.class)
                        .single()
                > 0;
    }

    /** @return false when the id was already recorded */
    public boolean record(UUID messageId, String contractNegotiationId, Instant now) {
        return jdbc.sql("INSERT INTO processed_message (message_id, contract_negotiation_id, received_at)"
                                + " VALUES (?, ?, ?) ON CONFLICT DO NOTHING")
                        .params(messageId, contractNegotiationId, UsageContractStore.ts(now))
                        .update()
                == 1;
    }
}
