package eu.simpl.onboarding.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

/** Persistence of RuleExecution (see docs/architecture.md for the CDM trace). */
@Entity
@Table(name = "rule_execution")
public class RuleExecutionEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "request_id")
    private UUID requestId;

    @Column(name = "source_rule_id")
    private UUID sourceRuleId;

    @Column(name = "anchor_document_id")
    private UUID anchorDocumentId;

    @Column(name = "document_ids")
    private String documentIds;

    @Column(name = "position")
    private int position;

    @Column(name = "definition")
    private String definition;

    @Column(name = "required")
    private boolean required;

    @Column(name = "for_approval")
    private boolean forApproval;

    @Column(name = "status")
    private String status;

    @Column(name = "remarks")
    private String remarks;

    @Column(name = "execution_start")
    private Instant executionStart;

    @Column(name = "execution_end")
    private Instant executionEnd;

    @Column(name = "run_token")
    private UUID runToken;


    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public void setRequestId(UUID requestId) {
        this.requestId = requestId;
    }

    public UUID getSourceRuleId() {
        return sourceRuleId;
    }

    public void setSourceRuleId(UUID sourceRuleId) {
        this.sourceRuleId = sourceRuleId;
    }

    public UUID getAnchorDocumentId() {
        return anchorDocumentId;
    }

    public void setAnchorDocumentId(UUID anchorDocumentId) {
        this.anchorDocumentId = anchorDocumentId;
    }

    public String getDocumentIds() {
        return documentIds;
    }

    public void setDocumentIds(String documentIds) {
        this.documentIds = documentIds;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public String getDefinition() {
        return definition;
    }

    public void setDefinition(String definition) {
        this.definition = definition;
    }

    public boolean getRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public boolean getForApproval() {
        return forApproval;
    }

    public void setForApproval(boolean forApproval) {
        this.forApproval = forApproval;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public Instant getExecutionStart() {
        return executionStart;
    }

    public void setExecutionStart(Instant executionStart) {
        this.executionStart = executionStart;
    }

    public Instant getExecutionEnd() {
        return executionEnd;
    }

    public void setExecutionEnd(Instant executionEnd) {
        this.executionEnd = executionEnd;
    }

    public UUID getRunToken() {
        return runToken;
    }

    public void setRunToken(UUID runToken) {
        this.runToken = runToken;
    }
}
