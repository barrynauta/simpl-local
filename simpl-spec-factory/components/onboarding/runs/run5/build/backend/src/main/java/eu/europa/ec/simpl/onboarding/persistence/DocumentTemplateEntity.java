package eu.europa.ec.simpl.onboarding.persistence;

import eu.europa.ec.simpl.onboarding.domain.DocumentType;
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

/** A document template of an onboarding procedure template (CDM OnboardingDocumentTemplate). */
@Entity
@Table(name = "document_template")
public class DocumentTemplateEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_id")
    private OnboardingTemplateEntity template;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false)
    private boolean mandatory;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "mime_type_id")
    private MimeTypeEntity mimeType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentType type;

    @Column(name = "creation_timestamp", nullable = false)
    private Instant creationTimestamp;

    @Column(name = "update_timestamp", nullable = false)
    private Instant updateTimestamp;

    protected DocumentTemplateEntity() {}

    public DocumentTemplateEntity(UUID id, OnboardingTemplateEntity template, DocumentType type, Instant now) {
        this.id = id;
        this.template = template;
        this.type = type;
        this.creationTimestamp = now;
        this.updateTimestamp = now;
    }

    public UUID getId() {
        return id;
    }

    public OnboardingTemplateEntity getTemplate() {
        return template;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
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

    public MimeTypeEntity getMimeType() {
        return mimeType;
    }

    public DocumentType getType() {
        return type;
    }

    public Instant getCreationTimestamp() {
        return creationTimestamp;
    }

    public Instant getUpdateTimestamp() {
        return updateTimestamp;
    }

    public void update(
            String newName, String newDescription, boolean newMandatory, MimeTypeEntity newMime, Instant now) {
        this.name = newName;
        this.description = newDescription;
        this.mandatory = newMandatory;
        this.mimeType = newMime;
        this.updateTimestamp = now;
    }
}
