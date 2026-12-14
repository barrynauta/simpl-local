package eu.europa.ec.simpl.onboarding.persistence;

import eu.europa.ec.simpl.onboarding.domain.DocumentType;
import jakarta.persistence.Basic;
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
 * A document slot of a request (CDM OnboardingDocument). The document template data is copied at creation so the
 * slot survives later template changes; a slot requested by the NOTARY has no document template.
 */
@Entity
@Table(name = "request_document")
public class RequestDocumentEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id")
    private OnboardingRequestEntity request;

    @Column(nullable = false)
    private int position;

    @Column(name = "document_template_id")
    private UUID documentTemplateId;

    @Column(name = "template_name")
    private String templateName;

    @Column(name = "template_description")
    private String templateDescription;

    @Column(name = "template_mandatory")
    private Boolean templateMandatory;

    @Enumerated(EnumType.STRING)
    @Column(name = "template_type")
    private DocumentType templateType;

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

    @Column(name = "requested_by_notary", nullable = false)
    private boolean requestedByNotary;

    private String filename;

    private Long filesize;

    @Basic(fetch = FetchType.LAZY)
    @Column(columnDefinition = "bytea")
    private byte[] content;

    @Column(name = "content_version", nullable = false)
    private long contentVersion;

    @Column(name = "creation_timestamp", nullable = false)
    private Instant creationTimestamp;

    @Column(name = "update_timestamp", nullable = false)
    private Instant updateTimestamp;

    protected RequestDocumentEntity() {}

    public RequestDocumentEntity(UUID id, OnboardingRequestEntity request, int position, Instant now) {
        this.id = id;
        this.request = request;
        this.position = position;
        this.creationTimestamp = now;
        this.updateTimestamp = now;
    }

    /** Copies a document template into this slot (D14: template defaults copied at creation). */
    public void copyTemplate(DocumentTemplateEntity template) {
        this.documentTemplateId = template.getId();
        this.templateName = template.getName();
        this.templateDescription = template.getDescription();
        this.templateMandatory = template.isMandatory();
        this.templateType = template.getType();
        this.description = template.getDescription();
        this.mandatory = template.isMandatory();
        this.type = template.getType();
        setMimeType(template.getMimeType());
        this.requestedByNotary = false;
    }

    /** Makes this slot an additional document requested by the NOTARY (D10). */
    public void requestedByNotary(String newDescription, MimeTypeEntity mime) {
        this.description = newDescription;
        this.mandatory = true;
        this.type = DocumentType.UPLOAD;
        this.requestedByNotary = true;
        setMimeType(mime);
    }

    private void setMimeType(MimeTypeEntity mime) {
        if (mime != null) {
            this.mimeTypeId = mime.getId();
            this.mimeTypeValue = mime.getValue();
            this.mimeTypeDescription = mime.getDescription();
        }
    }

    /** Stores new content; every content change bumps the version so rule executions can be reset (D8, D10). */
    public void storeContent(String newFilename, byte[] newContent, Instant now) {
        this.filename = newFilename;
        this.content = newContent;
        this.filesize = (long) newContent.length;
        this.contentVersion++;
        this.updateTimestamp = now;
    }

    /** Removes the content and file name; the slot stays (D10). */
    public void clearContent(Instant now) {
        this.filename = null;
        this.content = null;
        this.filesize = null;
        this.contentVersion++;
        this.updateTimestamp = now;
    }

    public boolean hasContent() {
        return filesize != null && filesize > 0;
    }

    public UUID getId() {
        return id;
    }

    public OnboardingRequestEntity getRequest() {
        return request;
    }

    public int getPosition() {
        return position;
    }

    public UUID getDocumentTemplateId() {
        return documentTemplateId;
    }

    public String getTemplateName() {
        return templateName;
    }

    public String getTemplateDescription() {
        return templateDescription;
    }

    public Boolean getTemplateMandatory() {
        return templateMandatory;
    }

    public DocumentType getTemplateType() {
        return templateType;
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

    public boolean isRequestedByNotary() {
        return requestedByNotary;
    }

    public String getFilename() {
        return filename;
    }

    public Long getFilesize() {
        return filesize;
    }

    public byte[] getContent() {
        return content;
    }

    public long getContentVersion() {
        return contentVersion;
    }

    public Instant getCreationTimestamp() {
        return creationTimestamp;
    }

    public Instant getUpdateTimestamp() {
        return updateTimestamp;
    }
}
