package eu.simpl.contract.manager.store;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Metadata of Contract Clause documents (D25); the bytes live in object storage. */
@Repository
public class DocumentStore {

    private final JdbcClient jdbc;

    public DocumentStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(DocumentMetadata d) {
        jdbc.sql("INSERT INTO contract_clause_document (document_id, document_name, media_type, hash, size_bytes,"
                        + " object_key, created_date) VALUES (?, ?, ?, ?, ?, ?, ?)")
                .params(
                        d.documentId(),
                        d.documentName(),
                        d.mediaType(),
                        d.hash(),
                        d.sizeBytes(),
                        d.documentId().toString(),
                        UsageContractStore.ts(d.createdDate()))
                .update();
    }

    public Optional<DocumentMetadata> find(UUID documentId) {
        return jdbc.sql("SELECT document_id, document_name, media_type, hash, size_bytes, created_date"
                        + " FROM contract_clause_document WHERE document_id = ?")
                .param(documentId)
                .query((rs, row) -> new DocumentMetadata(
                        rs.getObject("document_id", UUID.class),
                        rs.getString("document_name"),
                        rs.getString("media_type"),
                        rs.getString("hash"),
                        rs.getLong("size_bytes"),
                        UsageContractStore.instant(rs, "created_date")))
                .optional();
    }

    /** Metadata of one stored document. */
    public record DocumentMetadata(
            UUID documentId, String documentName, String mediaType, String hash, long sizeBytes, Instant createdDate) {}
}
