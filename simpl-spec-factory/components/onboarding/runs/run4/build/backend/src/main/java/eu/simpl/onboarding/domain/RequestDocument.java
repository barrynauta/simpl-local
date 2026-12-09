package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A document slot of a request (CDM OnboardingDocument), a snapshot of its document template. */
@Entity
@Table(name = "request_document")
public class RequestDocument {
    @Id
    public UUID id;
    @Column(name = "request_id")
    public UUID requestId;
    @Column(name = "document_template_id")
    public UUID documentTemplateId;
    public String name;
    public String description;
    @Column(name = "mime_type_id")
    public UUID mimeTypeId;
    @Column(name = "mime_value")
    public String mimeValue;
    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type")
    public DocumentType docType;
    public boolean mandatory;
    @Column(name = "requested_by_notary")
    public boolean requestedByNotary;
    public String filename;
    public long filesize;
    @Column(name = "content_version")
    public long contentVersion;
    public int position;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;

    public boolean hasContent() {
        return filesize > 0;
    }
}
