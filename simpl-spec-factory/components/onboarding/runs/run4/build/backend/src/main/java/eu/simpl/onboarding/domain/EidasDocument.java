package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** eIDAS attributes parsed from the fetched eIDAS document (JSON list of {uri, friendlyName, value}). */
@Entity
@Table(name = "eidas_document")
public class EidasDocument {
    @Id
    @Column(name = "document_id")
    public UUID documentId;
    public String attributes;
    @Column(name = "fetched_at")
    public Instant fetchedAt;
}
