package eu.simpl.contract.manager.store;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Metadata of Contract Clause documents (D25); the bytes live in object storage. */
@Repository
public class DocumentStore {
    /** Document metadata. */
    public record Document(
            String documentId,
            String documentName,
            String mediaType,
            String hash,
            long sizeBytes,
            String objectKey,
            Instant createdDate) {}

    private final JdbcClient jdbc;

    public DocumentStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(Document d) {
        jdbc.sql("INSERT INTO contract_clause_document (document_id, document_name, media_type, hash, size_bytes,"
                        + " object_key, created_date) VALUES (:i, :n, :m, :h, :s, :k, :t)")
                .param("i", d.documentId())
                .param("n", d.documentName())
                .param("m", d.mediaType())
                .param("h", d.hash())
                .param("s", d.sizeBytes())
                .param("k", d.objectKey())
                .param("t", Timestamp.from(d.createdDate()))
                .update();
    }

    public Optional<Document> find(String id) {
        return jdbc.sql("SELECT * FROM contract_clause_document WHERE document_id = :i")
                .param("i", id)
                .query((rs, n) -> new Document(
                        rs.getString("document_id"),
                        rs.getString("document_name"),
                        rs.getString("media_type"),
                        rs.getString("hash"),
                        rs.getLong("size_bytes"),
                        rs.getString("object_key"),
                        rs.getTimestamp("created_date").toInstant()))
                .optional();
    }
}
