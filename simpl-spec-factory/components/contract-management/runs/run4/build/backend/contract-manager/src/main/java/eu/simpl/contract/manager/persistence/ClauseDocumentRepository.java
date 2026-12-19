package eu.simpl.contract.manager.persistence;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Metadata of Contract Clause documents (D25). */
@Repository
public class ClauseDocumentRepository {

    private final JdbcClient jdbc;

    public ClauseDocumentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID id, String name, String mediaType, String hash, long size, Instant now) {
        jdbc.sql("INSERT INTO contract_clause_document (document_id, document_name, media_type, hash, size_bytes,"
                        + " object_key, created_date) VALUES (?, ?, ?, ?, ?, ?, ?)")
                .params(id, name, mediaType, hash, size, id.toString(), Timestamp.from(now))
                .update();
    }
}
