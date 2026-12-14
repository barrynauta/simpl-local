package eu.europa.ec.simpl.onboarding.persistence;

import eu.europa.ec.simpl.onboarding.domain.TimeUnit;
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

/** Onboarding procedure template (CDM OnboardingTemplate). */
@Entity
@Table(name = "onboarding_template")
public class OnboardingTemplateEntity {

    @Id
    private UUID id;

    @Version
    private long version;

    @Column(name = "participant_type", nullable = false, unique = true)
    private String participantType;

    private String description;

    @Column(name = "expiration_timeframe", nullable = false)
    private long expirationTimeframe;

    @Enumerated(EnumType.STRING)
    @Column(name = "expiration_timeframe_time_unit", nullable = false)
    private TimeUnit expirationTimeframeTimeUnit;

    @Column(name = "application_instructions")
    private String applicationInstructions;

    @Column(name = "creation_timestamp", nullable = false)
    private Instant creationTimestamp;

    @Column(name = "update_timestamp", nullable = false)
    private Instant updateTimestamp;

    @ElementCollection
    @CollectionTable(name = "template_identity_attribute", joinColumns = @JoinColumn(name = "template_id"))
    @OrderColumn(name = "position")
    @Column(name = "code")
    private List<String> identityAttributes = new ArrayList<>();

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<DocumentTemplateEntity> documentTemplates = new ArrayList<>();

    protected OnboardingTemplateEntity() {}

    public OnboardingTemplateEntity(UUID id, Instant now) {
        this.id = id;
        this.creationTimestamp = now;
        this.updateTimestamp = now;
    }

    public UUID getId() {
        return id;
    }

    public String getParticipantType() {
        return participantType;
    }

    public void setParticipantType(String participantType) {
        this.participantType = participantType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public long getExpirationTimeframe() {
        return expirationTimeframe;
    }

    public void setExpirationTimeframe(long expirationTimeframe) {
        this.expirationTimeframe = expirationTimeframe;
    }

    public TimeUnit getExpirationTimeframeTimeUnit() {
        return expirationTimeframeTimeUnit;
    }

    public void setExpirationTimeframeTimeUnit(TimeUnit unit) {
        this.expirationTimeframeTimeUnit = unit;
    }

    public String getApplicationInstructions() {
        return applicationInstructions;
    }

    public void setApplicationInstructions(String applicationInstructions) {
        this.applicationInstructions = applicationInstructions;
    }

    public Instant getCreationTimestamp() {
        return creationTimestamp;
    }

    public Instant getUpdateTimestamp() {
        return updateTimestamp;
    }

    public void touch(Instant now) {
        this.updateTimestamp = now;
    }

    public List<String> getIdentityAttributes() {
        return identityAttributes;
    }

    public void replaceIdentityAttributes(List<String> codes) {
        identityAttributes.clear();
        identityAttributes.addAll(codes);
    }

    public List<DocumentTemplateEntity> getDocumentTemplates() {
        return documentTemplates;
    }
}
