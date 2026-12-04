package eu.simpl.onboarding.persistence;

import eu.simpl.onboarding.domain.ExpirationTimeUnit;
import eu.simpl.onboarding.domain.ParticipantType;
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
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Onboarding procedure template (CDM OnboardingTemplate), at most one per participant type (decision D21). */
@Entity
@Table(name = "onboarding_template")
public class TemplateEntity {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "participant_type", nullable = false)
    private ParticipantType participantType;

    @Column(nullable = false)
    private String description;

    @Column(name = "application_instructions")
    private String applicationInstructions;

    @Column(name = "expiration_timeframe", nullable = false)
    private int expirationTimeframe;

    @Enumerated(EnumType.STRING)
    @Column(name = "expiration_unit", nullable = false)
    private ExpirationTimeUnit expirationUnit;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<DocumentTemplateEntity> documentTemplates = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "template_identity_attribute", joinColumns = @JoinColumn(name = "template_id"))
    @OrderColumn(name = "position")
    @Column(name = "code", nullable = false)
    private List<String> identityAttributes = new ArrayList<>();

    protected TemplateEntity() {}

    public TemplateEntity(UUID id, Instant now) {
        this.id = id;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public ParticipantType getParticipantType() {
        return participantType;
    }

    public void setParticipantType(ParticipantType participantType) {
        this.participantType = participantType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getApplicationInstructions() {
        return applicationInstructions;
    }

    public void setApplicationInstructions(String applicationInstructions) {
        this.applicationInstructions = applicationInstructions;
    }

    public int getExpirationTimeframe() {
        return expirationTimeframe;
    }

    public void setExpirationTimeframe(int expirationTimeframe) {
        this.expirationTimeframe = expirationTimeframe;
    }

    public ExpirationTimeUnit getExpirationUnit() {
        return expirationUnit;
    }

    public void setExpirationUnit(ExpirationTimeUnit expirationUnit) {
        this.expirationUnit = expirationUnit;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void touch(Instant now) {
        this.updatedAt = now;
    }

    public List<DocumentTemplateEntity> getDocumentTemplates() {
        return documentTemplates;
    }

    public List<String> getIdentityAttributes() {
        return identityAttributes;
    }

    public void replaceIdentityAttributes(List<String> codes) {
        identityAttributes.clear();
        identityAttributes.addAll(codes);
    }
}
