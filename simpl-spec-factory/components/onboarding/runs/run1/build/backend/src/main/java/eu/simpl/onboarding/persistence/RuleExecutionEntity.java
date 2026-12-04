package eu.simpl.onboarding.persistence;

import eu.simpl.onboarding.domain.RuleExecutionStatus;
import eu.simpl.onboarding.domain.RuleType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * One run record of a rule for one request (CDM OnboardingValidationRuleExecution). It carries a snapshot of the rule
 * taken at request creation (decision D8), so later rule changes or deletions do not touch it.
 */
@Entity
@Table(name = "rule_execution")
public class RuleExecutionEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id")
    private RequestEntity request;

    @Column(name = "document_id")
    private UUID documentId;

    @Column(name = "source_rule_id")
    private UUID sourceRuleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false)
    private RuleType ruleType;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false)
    private boolean required;

    @Column(name = "for_approval", nullable = false)
    private boolean forApproval;

    @Column(nullable = false)
    private String definition;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RuleExecutionStatus status;

    private String remarks;

    @Column(name = "execution_start")
    private Instant executionStart;

    @Column(name = "execution_end")
    private Instant executionEnd;

    @Column(nullable = false)
    private int position;

    protected RuleExecutionEntity() {}

    public RuleExecutionEntity(
            UUID id, RequestEntity request, ValidationRuleEntity rule, UUID documentId, int position) {
        this.id = id;
        this.request = request;
        this.sourceRuleId = rule.getId();
        this.ruleType = rule.getRuleType();
        this.name = rule.getName();
        this.description = rule.getDescription();
        this.required = rule.isRequired();
        this.forApproval = rule.isForApproval();
        this.definition = rule.getDefinition();
        this.documentId = documentId;
        this.position = position;
        this.status = RuleExecutionStatus.NOT_EXECUTED;
    }

    /** Back to NOT_EXECUTED when its document content changes or is deleted (glossary rule execution transitions). */
    public void reset() {
        this.status = RuleExecutionStatus.NOT_EXECUTED;
        this.remarks = null;
        this.executionStart = null;
        this.executionEnd = null;
    }

    public void start(Instant now) {
        this.status = RuleExecutionStatus.IN_PROGRESS;
        this.remarks = null;
        this.executionStart = now;
        this.executionEnd = null;
    }

    public void finish(RuleExecutionStatus outcome, String remarksJson, Instant now) {
        this.status = outcome;
        this.remarks = remarksJson;
        this.executionEnd = now;
    }

    public UUID getId() {
        return id;
    }

    public RequestEntity getRequest() {
        return request;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public UUID getSourceRuleId() {
        return sourceRuleId;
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

    public boolean isRequired() {
        return required;
    }

    public boolean isForApproval() {
        return forApproval;
    }

    public String getDefinition() {
        return definition;
    }

    public RuleExecutionStatus getStatus() {
        return status;
    }

    public String getRemarks() {
        return remarks;
    }

    public Instant getExecutionStart() {
        return executionStart;
    }

    public Instant getExecutionEnd() {
        return executionEnd;
    }
}
