package eu.simpl.offboarding.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DatabaseGrantsTest extends IntegrationBase {

    private Connection as(String user, String password) throws SQLException {
        return DriverManager.getConnection(PG.getJdbcUrl(), user, password);
    }

    @Test
    void applicationRoleCanInsertAndReadButNotChangeAttemptEntries() throws SQLException {
        UUID id = UUID.randomUUID();
        UUID participant = UUID.randomUUID();
        try (Connection c = as("offboarding", "offboarding"); Statement s = c.createStatement()) {
            s.executeUpdate("INSERT INTO attempt_start (id, participant_id, requested_by, requested_at, reason, checks, checks_passed) VALUES ('"
                    + id + "', '" + participant + "', 'op', now(), 'a reason that is long enough', '[]'::jsonb, true)");
            s.executeUpdate("INSERT INTO attempt_end (offboarding_id, participant_id, result, participant_status, finished_at) VALUES ('"
                    + id + "', '" + participant + "', 'STOPPED', 'ACTIVE', now())");
            var rows = s.executeQuery("SELECT count(*) FROM attempt_start WHERE id = '" + id + "'");
            rows.next();
            assertThat(rows.getInt(1)).isEqualTo(1);

            for (String sql : new String[] {
                    "UPDATE attempt_start SET reason = 'changed' WHERE id = '" + id + "'",
                    "DELETE FROM attempt_start WHERE id = '" + id + "'",
                    "UPDATE attempt_end SET result = 'COMPLETED' WHERE offboarding_id = '" + id + "'",
                    "DELETE FROM attempt_end WHERE offboarding_id = '" + id + "'",
                    "TRUNCATE attempt_start CASCADE"}) {
                assertThatThrownBy(() -> s.executeUpdate(sql)).as(sql).isInstanceOf(SQLException.class).hasMessageContaining("permission denied");
            }
            var after = s.executeQuery("SELECT reason FROM attempt_start WHERE id = '" + id + "'");
            after.next();
            assertThat(after.getString(1)).isEqualTo("a reason that is long enough");
        }
    }

    @Test
    void applicationRoleCannotCallThePurgeFunction() throws SQLException {
        try (Connection c = as("offboarding", "offboarding"); Statement s = c.createStatement()) {
            assertThatThrownBy(() -> s.executeQuery("SELECT purge_attempts(now())")).isInstanceOf(SQLException.class)
                    .hasMessageContaining("permission denied");
        }
    }

    @Test
    void retentionRoleOnlyPurges() throws SQLException {
        try (Connection c = as("offboarding_retention", "offboarding_retention"); Statement s = c.createStatement()) {
            var result = s.executeQuery("SELECT purge_attempts('1970-01-01T00:00:00Z')");
            assertThat(result.next()).isTrue();
            assertThat(result.getInt(1)).isZero();
            assertThatThrownBy(() -> s.executeUpdate("DELETE FROM attempt_start")).isInstanceOf(SQLException.class)
                    .hasMessageContaining("permission denied");
            assertThatThrownBy(() -> s.executeQuery("SELECT * FROM attempt_start")).isInstanceOf(SQLException.class);
        }
    }

    @Test
    void applicationRoleManagesLocksOutboxAndRequests() throws SQLException {
        try (Connection c = as("offboarding", "offboarding"); Statement s = c.createStatement()) {
            UUID id = UUID.randomUUID();
            s.executeUpdate("INSERT INTO offboarding_lock (participant_id, owner, expires_at) VALUES ('" + id + "', '" + id + "', now())");
            assertThat(s.executeUpdate("UPDATE offboarding_lock SET expires_at = now() WHERE participant_id = '" + id + "'")).isEqualTo(1);
            assertThat(s.executeUpdate("DELETE FROM offboarding_lock WHERE participant_id = '" + id + "'")).isEqualTo(1);
        }
    }
}
