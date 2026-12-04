package eu.simpl.onboarding.persistence;

import eu.simpl.onboarding.domain.RuleType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * A validation rule of a template (CDM ValidationRule and its specialisations). The type-specific part (document
 * template, validation URI, composite children, eIDAS condition) is kept as JSON in 'definition'.
 */
@Entity
@Table(name = "validation_rule")
public class ValidationRuleEntity {

    @Id
    private UUID id;

    @Column(name = "template_id", nullable = false)
    private UUID templateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false)
    private RuleType ruleType;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(name = "valid_since", nullable = false)
    private Instant validSince;

    @Column(name = "valid_to")
    private Instant validTo;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "for_approval", nullable = false)
    private boolean forApproval;

    @Column(nullable = false)
    private boolean required;

    @Column(nullable = false)
    private String definition;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ValidationRuleEntity() {}

    public ValidationRuleEntity(UUID id, UUID templateId, RuleType ruleType, Instant now) {
        this.id = id;
        this.templateId = templateId;
        this.ruleType = ruleType;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(
            String newName,
            String newDescription,
            Instant newValidSince,
            Instant newValidTo,
            boolean newActive,
            boolean newForApproval,
            boolean newRequired,
            String newDefinition,
            Instant now) {
        this.name = newName;
        this.description = newDescription;
        this.validSince = newValidSince;
        this.validTo = newValidTo;
        this.active = newActive;
        this.forApproval = newForApproval;
        this.required = newRequired;
        this.definition = newDefinition;
        this.updatedAt = now;
    }

    /**
     * Tells whether the rule is snapshotted into a request created now (decision D8).
     *
     * @param now the creation time
     * @return true when active and validSince &lt;= now &lt; validTo (open end when validTo is empty)
     */
    public boolean isApplicableAt(Instant now) {
        return active && !validSince.isAfter(now) && (validTo == null || now.isBefore(validTo));
    }

    public UUID getId() {
        return id;
    }

    public UUID getTemplateId() {
        return templateId;
    }

    public RuleType getRuleType() {
        return ruleType;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Instant getValidSince() {
        return validSince;
    }

    public Instant getValidTo() {
        return validTo;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isForApproval() {
        return forApproval;
    }

    public boolean isRequired() {
        return required;
    }

    public String getDefinition() {
        return definition;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
