package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Onboarding procedure template (CDM OnboardingTemplate), at most one per participant type (D21). */
@Entity
@Table(name = "onboarding_template")
public class Template {
    @Id
    public UUID id;
    @Column(name = "participant_type_id")
    public UUID participantTypeId;
    public String description;
    @Column(name = "application_instructions")
    public String applicationInstructions;
    @Column(name = "expiration_timeframe")
    public long expirationTimeframe;
    @Enumerated(EnumType.STRING)
    @Column(name = "expiration_unit")
    public TimeUnitValue expirationUnit;
    @ElementCollection
    @CollectionTable(name = "template_identity_attribute", joinColumns = @JoinColumn(name = "template_id"))
    @OrderColumn(name = "position")
    @Column(name = "code")
    public List<String> identityAttributes = new ArrayList<>();
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;
}
