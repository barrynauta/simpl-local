package eu.simpl.onboarding.persistence;

import eu.simpl.onboarding.domain.DocumentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * A document slot of a request (CDM OnboardingDocument). The document template and mime type are copied at creation
 * (or at the NOTARY's request), so later template changes do not touch the request. Content lives in document_content.
 */
@Entity
@Table(name = "onboarding_document")
public class DocumentEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id")
    private RequestEntity request;

    @Column(name = "document_template_id")
    private UUID documentTemplateId;

    private String name;

    private String description;

    @Column(nullable = false)
    private boolean mandatory;

    @Column(name = "mime_type_id")
    private UUID mimeTypeId;

    @Column(name = "mime_type_value")
    private String mimeTypeValue;

    @Column(name = "mime_type_description")
    private String mimeTypeDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentType type;

    private String filename;

    @Column(nullable = false)
    private long filesize;

    @Column(nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DocumentEntity() {}

    public DocumentEntity(UUID id, RequestEntity request, int position, Instant now) {
        this.id = id;
        this.request = request;
        this.position = position;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void describe(
            UUID templateId, String newName, String newDescription, boolean isMandatory, DocumentType docType) {
        this.documentTemplateId = templateId;
        this.name = newName;
        this.description = newDescription;
        this.mandatory = isMandatory;
        this.type = docType;
    }

    public void mimeType(UUID mimeId, String value, String mimeDescription) {
        this.mimeTypeId = mimeId;
        this.mimeTypeValue = value;
        this.mimeTypeDescription = mimeDescription;
    }

    public void contentSet(String newFilename, long size, Instant now) {
        this.filename = newFilename;
        this.filesize = size;
        this.updatedAt = now;
    }

    public void contentRemoved(Instant now) {
        this.filename = null;
        this.filesize = 0;
        this.updatedAt = now;
    }

    public boolean hasContent() {
        return filesize > 0;
    }

    public UUID getId() {
        return id;
    }

    public RequestEntity getRequest() {
        return request;
    }

    public UUID getDocumentTemplateId() {
        return documentTemplateId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public boolean isMandatory() {
        return mandatory;
    }

    public UUID getMimeTypeId() {
        return mimeTypeId;
    }

    public String getMimeTypeValue() {
        return mimeTypeValue;
    }

    public String getMimeTypeDescription() {
        return mimeTypeDescription;
    }

    public DocumentType getType() {
        return type;
    }

    public String getFilename() {
        return filename;
    }

    public long getFilesize() {
        return filesize;
    }

    public int getPosition() {
        return position;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
