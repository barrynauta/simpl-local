package eu.europa.ec.simpl.onboarding.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A managed MIME type (glossary: MIME type). */
@Entity
@Table(name = "mime_type")
public class MimeTypeEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String value;

    private String description;

    @Column(name = "creation_timestamp", nullable = false)
    private Instant creationTimestamp;

    @Column(name = "update_timestamp", nullable = false)
    private Instant updateTimestamp;

    protected MimeTypeEntity() {}

    public MimeTypeEntity(UUID id, String value, String description, Instant now) {
        this.id = id;
        this.value = value;
        this.description = description;
        this.creationTimestamp = now;
        this.updateTimestamp = now;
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

    public Instant getCreationTimestamp() {
        return creationTimestamp;
    }

    public Instant getUpdateTimestamp() {
        return updateTimestamp;
    }

    public void update(String newValue, String newDescription, Instant now) {
        this.value = newValue;
        this.description = newDescription;
        this.updateTimestamp = now;
    }
}
