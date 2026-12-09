package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Document template of a template (CDM OnboardingDocumentTemplate). */
@Entity
@Table(name = "document_template")
public class DocumentTemplate {
    @Id
    public UUID id;
    @Column(name = "template_id")
    public UUID templateId;
    public String name;
    public String description;
    public boolean mandatory;
    @Column(name = "mime_type_id")
    public UUID mimeTypeId;
    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type")
    public DocumentType docType;
    public int position;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;
}
