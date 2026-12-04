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

/** A document a template asks for (CDM OnboardingDocumentTemplate). */
@Entity
@Table(name = "document_template")
public class DocumentTemplateEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_id")
    private TemplateEntity template;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private boolean mandatory;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "mime_type_id")
    private MimeTypeEntity mimeType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentType type;

    @Column(nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DocumentTemplateEntity() {}

    public DocumentTemplateEntity(UUID id, TemplateEntity template, DocumentType type, Instant now) {
        this.id = id;
        this.template = template;
        this.type = type;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(
            String newName,
            String newDescription,
            boolean newMandatory,
            MimeTypeEntity newMime,
            int newPosition,
            Instant now) {
        boolean changed = !newName.equals(name)
                || !newDescription.equals(description)
                || newMandatory != mandatory
                || mimeType == null
                || !newMime.getId().equals(mimeType.getId());
        this.name = newName;
        this.description = newDescription;
        this.mandatory = newMandatory;
        this.mimeType = newMime;
        this.position = newPosition;
        if (changed) {
            this.updatedAt = now;
        }
    }

    public UUID getId() {
        return id;
    }

    public TemplateEntity getTemplate() {
        return template;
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
