package eu.europa.ec.simpl.onboarding.persistence;

import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One run record of a snapshotted rule for one request (CDM OnboardingValidationRuleExecution). */
@Entity
@Table(name = "rule_execution")
public class RuleExecutionEntity {

    @Id
    private UUID id;

    @Column(name = "request_id", nullable = false)
    private UUID requestId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "snapshot_id")
    private RuleSnapshotEntity snapshot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExecutionStatus status;

    @Column(columnDefinition = "text")
    private String remarks;

    @Column(name = "execution_start")
    private Instant executionStart;

    @Column(name = "execution_end")
    private Instant executionEnd;

    protected RuleExecutionEntity() {}

    public RuleExecutionEntity(UUID id, RuleSnapshotEntity snapshot) {
        this.id = id;
        this.snapshot = snapshot;
        this.requestId = snapshot.getRequest().getId();
        this.status = ExecutionStatus.NOT_EXECUTED;
    }

    public void reset() {
        this.status = ExecutionStatus.NOT_EXECUTED;
        this.remarks = null;
        this.executionStart = null;
        this.executionEnd = null;
    }

    public void start(Instant now) {
        this.status = ExecutionStatus.IN_PROGRESS;
        this.remarks = null;
        this.executionStart = now;
        this.executionEnd = null;
    }

    public void finish(ExecutionStatus outcome, String remarksJson, Instant now) {
        this.status = outcome;
        this.remarks = remarksJson;
        this.executionEnd = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public RuleSnapshotEntity getSnapshot() {
        return snapshot;
    }

    public ExecutionStatus getStatus() {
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
