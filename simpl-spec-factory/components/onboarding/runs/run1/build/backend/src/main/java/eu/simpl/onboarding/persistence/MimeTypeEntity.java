package eu.simpl.onboarding.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A managed MIME type (glossary 'MIME type'; CDM: to add MimeType). */
@Entity
@Table(name = "mime_type")
public class MimeTypeEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String value;

    @Column(nullable = false)
    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MimeTypeEntity() {}

    public MimeTypeEntity(UUID id, String value, String description, Instant now) {
        this.id = id;
        this.value = value;
        this.description = description;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getValue() {
        return value;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void update(String newValue, String newDescription, Instant now) {
        this.value = newValue;
        this.description = newDescription;
        this.updatedAt = now;
    }
}
