package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Managed MIME type value (glossary: MIME type), unique by exact value (D63 settled). */
@Entity
@Table(name = "mime_type")
public class MimeType {
    @Id
    public UUID id;
    public String value;
    public String description;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;
}
