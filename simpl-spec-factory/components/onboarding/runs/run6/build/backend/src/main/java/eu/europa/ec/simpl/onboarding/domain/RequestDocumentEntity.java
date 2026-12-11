package eu.europa.ec.simpl.onboarding.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * A document slot of a request. The content itself is not mapped here, so loading a request never loads the files;
 * the repository reads and writes it on its own.
 */
@Entity
@Table(name = "request_document")
public class RequestDocumentEntity {
    @Id
    public UUID id;

    @Column(nullable = false)
    public int position;

    @Column(name = "document_template_id")
    public UUID documentTemplateId;

    @Column(name = "template_name")
    public String templateName;

    @Column(name = "template_description")
    public String templateDescription;

    public String description;

    @Column(nullable = false)
    public boolean mandatory;

    @Column(name = "mime_type_id")
    public UUID mimeTypeId;

    @Column(name = "mime_value")
    public String mimeValue;

    @Column(name = "mime_description")
    public String mimeDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public DocumentType type;

    public String filename;

    public Long filesize;

    @Column(name = "content_version", nullable = false)
    public int contentVersion;

    @Column(name = "requested_by_notary", nullable = false)
    public boolean requestedByNotary;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    public boolean hasContent() {
        return filesize != null && filesize > 0;
    }
}
