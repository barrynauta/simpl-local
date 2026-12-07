package eu.simpl.onboarding.store;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The managed MIME type list (SIMPL-5115, D63). */
@Repository
public class MimeTypeStore {

    /** One stored MIME type. */
    public record MimeTypeRow(UUID id, String value, String description, Instant createdAt, Instant updatedAt) {}

    private final JdbcClient jdbc;

    public MimeTypeStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static MimeTypeRow map(ResultSet rs, int n) throws SQLException {
        return new MimeTypeRow(
                Db.uuid(rs, "id"),
                rs.getString("value"),
                rs.getString("description"),
                Db.instant(rs, "created_at"),
                Db.instant(rs, "updated_at"));
    }

    public static String key(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    public Optional<MimeTypeRow> find(UUID id) {
        return jdbc.sql("SELECT * FROM mime_type WHERE id = ?")
                .param(id)
                .query(MimeTypeStore::map)
                .optional();
    }

    public Optional<MimeTypeRow> findByValue(String value) {
        return jdbc.sql("SELECT * FROM mime_type WHERE value_key = ?")
                .param(key(value))
                .query(MimeTypeStore::map)
                .optional();
    }

    public long count() {
        return jdbc.sql("SELECT count(*) FROM mime_type").query(Long.class).single();
    }

    public List<MimeTypeRow> page(String orderBy, int limit, long offset) {
        return jdbc.sql("SELECT * FROM mime_type ORDER BY " + orderBy + " LIMIT ? OFFSET ?")
                .param(limit)
                .param(offset)
                .query(MimeTypeStore::map)
                .list();
    }

    public void insert(MimeTypeRow row) {
        jdbc.sql("INSERT INTO mime_type (id, value, value_key, description, created_at, updated_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)")
                .params(
                        row.id(),
                        row.value(),
                        key(row.value()),
                        row.description(),
                        Db.ts(row.createdAt()),
                        Db.ts(row.updatedAt()))
                .update();
    }

    public void update(MimeTypeRow row) {
        jdbc.sql("UPDATE mime_type SET value = ?, value_key = ?, description = ?, updated_at = ? WHERE id = ?")
                .params(row.value(), key(row.value()), row.description(), Db.ts(row.updatedAt()), row.id())
                .update();
    }

    public boolean inUse(UUID id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM document_template WHERE mime_type_id = :id) "
                        + "OR EXISTS (SELECT 1 FROM request_document WHERE mime_type_id = :id)")
                .param("id", id)
                .query(Boolean.class)
                .single();
    }

    public void delete(UUID id) {
        jdbc.sql("DELETE FROM mime_type WHERE id = ?").param(id).update();
    }
}
