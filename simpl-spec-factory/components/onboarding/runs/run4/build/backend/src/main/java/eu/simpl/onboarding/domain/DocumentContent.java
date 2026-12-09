package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.util.UUID;

/** Document content (E3: in PostgreSQL), kept apart so lists never load it. */
@Entity
@Table(name = "document_content")
public class DocumentContent {
    @Id
    @Column(name = "document_id")
    public UUID documentId;
    public byte[] content;
}
