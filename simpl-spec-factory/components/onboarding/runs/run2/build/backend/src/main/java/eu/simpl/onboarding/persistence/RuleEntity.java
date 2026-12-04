package eu.simpl.onboarding.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

/** Persistence of Rule (see docs/architecture.md for the CDM trace). */
@Entity
@Table(name = "validation_rule")
public class RuleEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "template_id")
    private UUID templateId;

    @Column(name = "parent_id")
    private UUID parentId;

    @Column(name = "position")
    private int position;

    @Column(name = "rule_type")
    private String ruleType;

    @Column(name = "name")
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "valid_since")
    private Instant validSince;

    @Column(name = "valid_to")
    private Instant validTo;

    @Column(name = "active")
    private Boolean active;

    @Column(name = "for_approval")
    private Boolean forApproval;

    @Column(name = "required")
    private Boolean required;

    @Column(name = "document_template_id")
    private UUID documentTemplateId;

    @Column(name = "validation_uri")
    private String validationUri;

    @Column(name = "strategy")
    private String strategy;

    @Column(name = "eidas_person_type")
    private String eidasPersonType;

    @Column(name = "eidas_attribute_id")
    private UUID eidasAttributeId;

    @Column(name = "eidas_condition")
    private String eidasCondition;

    @Column(name = "eidas_value")
    private String eidasValue;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;


    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getTemplateId() {
        return templateId;
    }

    public void setTemplateId(UUID templateId) {
        this.templateId = templateId;
    }

    public UUID getParentId() {
        return parentId;
    }

    public void setParentId(UUID parentId) {
        this.parentId = parentId;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public String getRuleType() {
        return ruleType;
    }

    public void setRuleType(String ruleType) {
        this.ruleType = ruleType;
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

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Boolean getForApproval() {
        return forApproval;
    }

    public void setForApproval(Boolean forApproval) {
        this.forApproval = forApproval;
    }

    public Boolean getRequired() {
        return required;
    }

    public void setRequired(Boolean required) {
        this.required = required;
    }

    public UUID getDocumentTemplateId() {
        return documentTemplateId;
    }

    public void setDocumentTemplateId(UUID documentTemplateId) {
        this.documentTemplateId = documentTemplateId;
    }

    public String getValidationUri() {
        return validationUri;
    }

    public void setValidationUri(String validationUri) {
        this.validationUri = validationUri;
    }

    public String getStrategy() {
        return strategy;
    }

    public void setStrategy(String strategy) {
        this.strategy = strategy;
    }

    public String getEidasPersonType() {
        return eidasPersonType;
    }

    public void setEidasPersonType(String eidasPersonType) {
        this.eidasPersonType = eidasPersonType;
    }

    public UUID getEidasAttributeId() {
        return eidasAttributeId;
    }

    public void setEidasAttributeId(UUID eidasAttributeId) {
        this.eidasAttributeId = eidasAttributeId;
    }

    public String getEidasCondition() {
        return eidasCondition;
    }

    public void setEidasCondition(String eidasCondition) {
        this.eidasCondition = eidasCondition;
    }

    public String getEidasValue() {
        return eidasValue;
    }

    public void setEidasValue(String eidasValue) {
        this.eidasValue = eidasValue;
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
