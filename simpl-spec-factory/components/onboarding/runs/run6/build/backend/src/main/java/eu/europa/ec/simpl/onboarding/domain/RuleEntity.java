package eu.europa.ec.simpl.onboarding.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A validation rule of a template; composite rules hold their children (D8). */
@Entity
@Table(name = "validation_rule")
public class RuleEntity {
    @Id
    public UUID id;

    @Column(name = "template_id", nullable = false)
    public UUID templateId;

    @Column(nullable = false)
    public int position;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false)
    public RuleType ruleType;

    @Column(nullable = false)
    public String name;

    @Column(nullable = false)
    public String description;

    @Column(name = "valid_since")
    public Instant validSince;

    @Column(name = "valid_to")
    public Instant validTo;

    @Column(nullable = false)
    public boolean active;

    @Column(name = "for_approval", nullable = false)
    public boolean forApproval;

    @Column(nullable = false)
    public boolean required;

    @Column(name = "document_template_id")
    public UUID documentTemplateId;

    @Column(name = "validation_uri")
    public String validationUri;

    @Enumerated(EnumType.STRING)
    public CompositeStrategy strategy;

    @Enumerated(EnumType.STRING)
    @Column(name = "eidas_person_type")
    public EidasPersonType eidasPersonType;

    @Column(name = "eidas_attribute_id")
    public UUID eidasAttributeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "eidas_condition")
    public EidasCondition eidasCondition;

    @Column(name = "eidas_value")
    public String eidasValue;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "parent_id")
    @OrderBy("position")
    public List<RuleEntity> children = new ArrayList<>();

    /** True when the rule is active and valid at the given instant (D8 snapshot rule). */
    public boolean isEffectiveAt(Instant now) {
        return active && (validSince == null || !validSince.isAfter(now)) && (validTo == null || validTo.isAfter(now));
    }
}
