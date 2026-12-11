package eu.europa.ec.simpl.onboarding.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** An onboarding procedure template, one per participant type (D21). */
@Entity
@Table(name = "onboarding_template")
public class TemplateEntity {
    @Id
    public UUID id;

    @Column(name = "participant_type_id", nullable = false)
    public UUID participantTypeId;

    @Column(nullable = false)
    public String description;

    @Column(name = "expiration_timeframe", nullable = false)
    public long expirationTimeframe;

    @Enumerated(EnumType.STRING)
    @Column(name = "expiration_unit", nullable = false)
    public TimeUnit expirationUnit;

    @Column(name = "application_instructions")
    public String applicationInstructions;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "template_id", nullable = false)
    @OrderBy("position")
    public List<DocumentTemplateEntity> documents = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "template_identity_attribute", joinColumns = @JoinColumn(name = "template_id"))
    @OrderColumn(name = "position")
    @Column(name = "code", nullable = false)
    public List<String> identityAttributes = new ArrayList<>();
}
