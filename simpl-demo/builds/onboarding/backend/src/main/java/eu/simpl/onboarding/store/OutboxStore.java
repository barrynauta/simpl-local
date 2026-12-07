package eu.simpl.onboarding.store;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The mail outbox (D71) and the accounts marked for deletion (D13). */
@Repository
public class OutboxStore {

    /** One mail to send. recipient is an address, or ROLE:<role> to expand at send time. */
    public record MailRow(UUID id, String recipient, String firstName, String subject, String body, int attempts) {}

    private final JdbcClient jdbc;

    public OutboxStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void add(String recipient, String firstName, String subject, String body) {
        Instant now = Db.now();
        jdbc.sql(
                        "INSERT INTO mail_outbox (id, recipient, first_name, subject, body, status, attempts, next_attempt_at, "
                                + "created_at) VALUES (?,?,?,?,?,'PENDING',0,?,?)")
                .params(UUID.randomUUID(), recipient, firstName, subject, body, Db.ts(now), Db.ts(now))
                .update();
    }

    public List<MailRow> due(int limit) {
        return jdbc.sql("SELECT * FROM mail_outbox WHERE status = 'PENDING' AND next_attempt_at <= now() "
                        + "ORDER BY created_at LIMIT ?")
                .param(limit)
                .query((rs, n) -> new MailRow(
                        Db.uuid(rs, "id"),
                        rs.getString("recipient"),
                        rs.getString("first_name"),
                        rs.getString("subject"),
                        rs.getString("body"),
                        rs.getInt("attempts")))
                .list();
    }

    public void sent(UUID id) {
        jdbc.sql("DELETE FROM mail_outbox WHERE id = ?").param(id).update();
    }

    public void retryLater(UUID id, int attempts, Instant next, boolean failed) {
        jdbc.sql("UPDATE mail_outbox SET attempts = ?, next_attempt_at = ?, status = ? WHERE id = ?")
                .params(attempts, Db.ts(next), failed ? "FAILED" : "PENDING", id)
                .update();
    }

    public void replace(UUID id, List<MailRow> expanded) {
        for (MailRow row : expanded) {
            add(row.recipient(), row.firstName(), row.subject(), row.body());
        }
        sent(id);
    }

    public void markAccountForDeletion(String sub) {
        jdbc.sql("INSERT INTO account_deletion (sub, requested_at) VALUES (?, ?) ON CONFLICT (sub) DO NOTHING")
                .params(sub, Db.ts(Db.now()))
                .update();
    }

    public List<String> accountsToDelete(int limit) {
        return jdbc.sql("SELECT sub FROM account_deletion ORDER BY requested_at LIMIT ?")
                .param(limit)
                .query(String.class)
                .list();
    }

    public void accountDeleted(String sub) {
        jdbc.sql("DELETE FROM account_deletion WHERE sub = ?").param(sub).update();
    }
}
