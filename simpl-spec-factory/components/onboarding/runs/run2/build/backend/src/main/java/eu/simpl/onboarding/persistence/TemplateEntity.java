package eu.simpl.onboarding.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

/** Persistence of Template (see docs/architecture.md for the CDM trace). */
@Entity
@Table(name = "onboarding_template")
public class TemplateEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "participant_type")
    private String participantType;

    @Column(name = "description")
    private String description;

    @Column(name = "expiration_timeframe")
    private int expirationTimeframe;

    @Column(name = "expiration_unit")
    private String expirationUnit;

    @Column(name = "application_instructions")
    private String applicationInstructions;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "template_identity_attribute", joinColumns = @JoinColumn(name = "template_id"))
    @OrderColumn(name = "position")
    @Column(name = "code")
    private List<String> identityAttributes = new ArrayList<>();

    public List<String> getIdentityAttributes() {
        return identityAttributes;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public int getExpirationTimeframe() {
        return expirationTimeframe;
    }

    public void setExpirationTimeframe(int expirationTimeframe) {
        this.expirationTimeframe = expirationTimeframe;
    }

    public String getExpirationUnit() {
        return expirationUnit;
    }

    public void setExpirationUnit(String expirationUnit) {
        this.expirationUnit = expirationUnit;
    }

    public String getApplicationInstructions() {
        return applicationInstructions;
    }

    public void setApplicationInstructions(String applicationInstructions) {
        this.applicationInstructions = applicationInstructions;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
