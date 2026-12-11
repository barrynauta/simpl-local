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

/** A rule copied into a request at creation (D8), with the execution state of the top-level rule. */
@Entity
@Table(name = "request_rule")
public class RequestRuleEntity {
    @Id
    public UUID id;

    @Column(name = "request_id", insertable = false, updatable = false)
    public UUID requestId;

    @Column(nullable = false)
    public int position;

    @Column(name = "source_rule_id")
    public UUID sourceRuleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false)
    public RuleType ruleType;

    @Column(nullable = false)
    public String name;

    @Column(nullable = false)
    public String description;

    @Column(name = "for_approval", nullable = false)
    public boolean forApproval;

    @Column(nullable = false)
    public boolean required;

    @Column(name = "document_id")
    public UUID documentId;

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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public ExecutionStatus status = ExecutionStatus.NOT_EXECUTED;

    /** JSON array of remarks. */
    public String remarks;

    @Column(name = "execution_start")
    public Instant executionStart;

    @Column(name = "execution_end")
    public Instant executionEnd;

    /** Content versions of the documents the last run read; a change means the rule must run again (D8). */
    @Column(name = "evaluated_signature")
    public String evaluatedSignature;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "parent_id")
    @OrderBy("position")
    public List<RequestRuleEntity> children = new ArrayList<>();
}
