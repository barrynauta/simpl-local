package eu.simpl.onboarding.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Document content (bytea), kept apart so lists and request reads never load it (decision E3, Q1). */
@Entity
@Table(name = "document_content")
public class DocumentContentEntity {

    @Id
    @Column(name = "document_id")
    private UUID documentId;

    @Column(nullable = false)
    private byte[] content;

    protected DocumentContentEntity() {}

    public DocumentContentEntity(UUID documentId, byte[] content) {
        this.documentId = documentId;
        this.content = content;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public byte[] getContent() {
        return content;
    }

    public void setContent(byte[] content) {
        this.content = content;
    }
}
