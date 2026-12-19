package eu.simpl.contract.manager.store;

import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Metadata of Contract Clause documents (D25). */
@Repository
public class DocumentRepository {

    private final JdbcClient jdbc;

    public DocumentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Stores the metadata of an uploaded document.
     *
     * @param document the metadata
     */
    public void insert(ContractClauseDocument document) {
        jdbc.sql("insert into contract_clause_document (document_id, document_name, media_type, hash, size_bytes,"
                        + " object_key, created_date) values (:id, :name, :type, :hash, :size, :key, :created)")
                .param("id", document.documentId())
                .param("name", document.documentName())
                .param("type", document.mediaType())
                .param("hash", document.hash())
                .param("size", document.sizeBytes())
                .param("key", document.objectKey())
                .param("created", Timestamp.from(document.createdDate()))
                .update();
    }

    public Optional<ContractClauseDocument> find(UUID documentId) {
        return jdbc.sql("select document_id, document_name, media_type, hash, size_bytes, object_key, created_date"
                        + " from contract_clause_document where document_id = :id")
                .param("id", documentId)
                .query((rs, row) -> new ContractClauseDocument(
                        rs.getObject("document_id", UUID.class),
                        rs.getString("document_name"),
                        rs.getString("media_type"),
                        rs.getString("hash"),
                        rs.getLong("size_bytes"),
                        rs.getString("object_key"),
                        rs.getTimestamp("created_date").toInstant()))
                .optional();
    }
}
