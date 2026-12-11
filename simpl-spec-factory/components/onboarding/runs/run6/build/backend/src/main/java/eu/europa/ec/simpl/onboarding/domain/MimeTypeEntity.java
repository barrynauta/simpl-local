package eu.europa.ec.simpl.onboarding.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** A managed MIME type (D11, D63). */
@Entity
@Table(name = "mime_type")
public class MimeTypeEntity {
    @Id
    public UUID id;

    @Column(nullable = false)
    public String value;

    @Column(nullable = false)
    public String description;
}
