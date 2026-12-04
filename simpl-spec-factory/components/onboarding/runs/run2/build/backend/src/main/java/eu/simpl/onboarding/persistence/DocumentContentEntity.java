package eu.simpl.onboarding.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

/** Persistence of DocumentContent (see docs/architecture.md for the CDM trace). */
@Entity
@Table(name = "document_content")
public class DocumentContentEntity {

    @Id
    @Column(name = "document_id")
    private UUID documentId;

    @Column(name = "content")
    private byte[] content;


    public UUID getDocumentId() {
        return documentId;
    }

    public void setDocumentId(UUID documentId) {
        this.documentId = documentId;
    }

    public byte[] getContent() {
        return content;
    }

    public void setContent(byte[] content) {
        this.content = content;
    }
}
