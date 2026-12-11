package eu.europa.ec.simpl.offboarding.store;

import static eu.europa.ec.simpl.offboarding.store.Sql.ts;
import static eu.europa.ec.simpl.offboarding.store.Sql.uuid;

import eu.europa.ec.simpl.offboarding.service.Stores;
import eu.europa.ec.simpl.offboarding.service.Stores.OutboxEntry;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/** The e-mail outbox; once SENT the recipient and the body are deleted (m24). */
public class JdbcOutbox implements Stores.Outbox {
    private final JdbcClient jdbc;

    public JdbcOutbox(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<OutboxEntry> queued(Instant triedBefore, int limit) {
        return jdbc.sql(
                        """
                select attempt_id, event_id, recipient, subject, body, correlation_id from email_outbox
                 where state = 'QUEUED' and (last_try is null or last_try < :before)
                 order by last_try nulls first, created_at limit :limit
                """)
                .param("before", ts(triedBefore))
                .param("limit", limit)
                .query((rs, n) -> new OutboxEntry(
                        uuid(rs, "attempt_id"),
                        uuid(rs, "event_id"),
                        rs.getString("recipient"),
                        rs.getString("subject"),
                        rs.getString("body"),
                        rs.getString("correlation_id")))
                .list();
    }

    @Override
    public void markSent(UUID attemptId, Instant at) {
        jdbc.sql(
                        """
                update email_outbox set state = 'SENT', recipient = null, subject = null, body = null,
                       sent_at = :at, last_try = :at, tries = tries + 1
                 where attempt_id = :id and state = 'QUEUED'
                """)
                .param("at", ts(at))
                .param("id", attemptId)
                .update();
    }

    @Override
    public void markFailed(UUID attemptId, Instant at) {
        jdbc.sql("update email_outbox set last_try = :at, tries = tries + 1 where attempt_id = :id")
                .param("at", ts(at))
                .param("id", attemptId)
                .update();
    }
}
