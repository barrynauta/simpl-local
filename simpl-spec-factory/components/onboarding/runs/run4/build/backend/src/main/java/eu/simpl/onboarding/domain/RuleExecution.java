package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** One run record of a snapshotted rule for one request (CDM OnboardingValidationRuleExecution). */
@Entity
@Table(name = "rule_execution")
public class RuleExecution {
    @Id
    public UUID id;
    @Column(name = "request_id")
    public UUID requestId;
    @Column(name = "document_id")
    public UUID documentId;
    @Column(name = "rule_id")
    public UUID ruleId;
    @Column(name = "rule_type")
    public String ruleType;
    public String name;
    @Column(name = "required_rule")
    public boolean requiredRule;
    @Column(name = "for_approval")
    public boolean forApproval;
    @Column(name = "rule_snapshot")
    public String ruleSnapshot;
    @Enumerated(EnumType.STRING)
    public ExecutionStatus status;
    public String remarks;
    @Column(name = "executed_content_version")
    public Long executedContentVersion;
    @Column(name = "execution_start")
    public Instant executionStart;
    @Column(name = "execution_end")
    public Instant executionEnd;
    public int position;
}
