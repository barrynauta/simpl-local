package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** A top-level validation rule of a template; the full rule tree is kept as JSON in {@code definition}. */
@Entity
@Table(name = "validation_rule")
public class ValidationRuleEntity {
    @Id
    public UUID id;
    @Column(name = "template_id")
    public UUID templateId;
    @Column(name = "rule_type")
    public String ruleType;
    public String name;
    public String definition;
    public int position;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;
}
