package eu.europa.ec.simpl.onboarding.persistence;

import eu.europa.ec.simpl.onboarding.domain.CompositeStrategy;
import eu.europa.ec.simpl.onboarding.domain.EidasCondition;
import eu.europa.ec.simpl.onboarding.domain.EidasPersonType;
import eu.europa.ec.simpl.onboarding.domain.RuleType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A validation rule of a template; composite rules hold child rules (CDM ValidationRule and subclasses). */
@Entity
@Table(name = "validation_rule")
public class ValidationRuleEntity {

    @Id
    private UUID id;

    @Column(name = "template_id", nullable = false)
    private UUID templateId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private ValidationRuleEntity parent;

    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<ValidationRuleEntity> children = new ArrayList<>();

    @Column(nullable = false)
    private int position;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false)
    private RuleType ruleType;

    @Column(nullable = false)
    private String name;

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

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "document_template_id")
    private DocumentTemplateEntity documentTemplate;

    @Column(name = "validation_uri")
    private String validationUri;

    @Enumerated(EnumType.STRING)
    private CompositeStrategy strategy;

    @Enumerated(EnumType.STRING)
    @Column(name = "eidas_person_type")
    private EidasPersonType eidasPersonType;

    @Column(name = "eidas_attribute_id")
    private UUID eidasAttributeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "eidas_attribute_condition")
    private EidasCondition eidasAttributeCondition;

    @Column(name = "eidas_attribute_value")
    private String eidasAttributeValue;

    @Column(name = "creation_timestamp", nullable = false)
    private Instant creationTimestamp;

    @Column(name = "update_timestamp", nullable = false)
    private Instant updateTimestamp;

    protected ValidationRuleEntity() {}

    public ValidationRuleEntity(UUID id, UUID templateId, RuleType ruleType, Instant now) {
        this.id = id;
        this.templateId = templateId;
        this.ruleType = ruleType;
        this.creationTimestamp = now;
        this.updateTimestamp = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getTemplateId() {
        return templateId;
    }

    public ValidationRuleEntity getParent() {
        return parent;
    }

    public void setParent(ValidationRuleEntity parent) {
        this.parent = parent;
    }

    public List<ValidationRuleEntity> getChildren() {
        return children;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public void setRuleType(RuleType ruleType) {
        this.ruleType = ruleType;
    }

    public RuleType getRuleType() {
        return ruleType;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Instant getValidSince() {
        return validSince;
    }

    public void setValidSince(Instant validSince) {
        this.validSince = validSince;
    }

    public Instant getValidTo() {
        return validTo;
    }

    public void setValidTo(Instant validTo) {
        this.validTo = validTo;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isForApproval() {
        return forApproval;
    }

    public void setForApproval(boolean forApproval) {
        this.forApproval = forApproval;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public DocumentTemplateEntity getDocumentTemplate() {
        return documentTemplate;
    }

    public void setDocumentTemplate(DocumentTemplateEntity documentTemplate) {
        this.documentTemplate = documentTemplate;
    }

    public String getValidationUri() {
        return validationUri;
    }

    public void setValidationUri(String validationUri) {
        this.validationUri = validationUri;
    }

    public CompositeStrategy getStrategy() {
        return strategy;
    }

    public void setStrategy(CompositeStrategy strategy) {
        this.strategy = strategy;
    }

    public EidasPersonType getEidasPersonType() {
        return eidasPersonType;
    }

    public void setEidasPersonType(EidasPersonType eidasPersonType) {
        this.eidasPersonType = eidasPersonType;
    }

    public UUID getEidasAttributeId() {
        return eidasAttributeId;
    }

    public void setEidasAttributeId(UUID eidasAttributeId) {
        this.eidasAttributeId = eidasAttributeId;
    }

    public EidasCondition getEidasAttributeCondition() {
        return eidasAttributeCondition;
    }

    public void setEidasAttributeCondition(EidasCondition eidasAttributeCondition) {
        this.eidasAttributeCondition = eidasAttributeCondition;
    }

    public String getEidasAttributeValue() {
        return eidasAttributeValue;
    }

    public void setEidasAttributeValue(String eidasAttributeValue) {
        this.eidasAttributeValue = eidasAttributeValue;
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

    /** True when the rule is enabled and valid at the given instant (D8 snapshot condition). */
    public boolean isActiveAndValidAt(Instant now) {
        return active && !validSince.isAfter(now) && (validTo == null || validTo.isAfter(now));
    }
}
