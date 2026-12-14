package eu.europa.ec.simpl.onboarding.persistence;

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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * The copy of a template rule taken into a request at creation (D8 snapshot, SIMPL-24263). The rule tree is kept as
 * JSON in {@code definition}; document template ids in it are replaced by the request's document ids.
 */
@Entity
@Table(name = "rule_snapshot")
public class RuleSnapshotEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id")
    private OnboardingRequestEntity request;

    @Column(nullable = false)
    private int position;

    @Column(name = "source_rule_id", nullable = false)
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

    @Column(name = "document_id")
    private UUID documentId;

    @Column(name = "referenced_documents", nullable = false)
    private String referencedDocuments;

    @Column(nullable = false, columnDefinition = "text")
    private String definition;

    @OneToOne(mappedBy = "snapshot", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private RuleExecutionEntity execution;

    protected RuleSnapshotEntity() {}

    public RuleSnapshotEntity(
            UUID id,
            OnboardingRequestEntity request,
            int position,
            UUID sourceRuleId,
            RuleType ruleType,
            String name,
            String description,
            boolean required,
            boolean forApproval,
            UUID documentId,
            List<UUID> referencedDocumentIds,
            String definition) {
        this.id = id;
        this.request = request;
        this.position = position;
        this.sourceRuleId = sourceRuleId;
        this.ruleType = ruleType;
        this.name = name;
        this.description = description;
        this.required = required;
        this.forApproval = forApproval;
        this.documentId = documentId;
        this.referencedDocuments = String.join(
                ",", referencedDocumentIds.stream().map(UUID::toString).toList());
        this.definition = definition;
    }

    public UUID getId() {
        return id;
    }

    public OnboardingRequestEntity getRequest() {
        return request;
    }

    public int getPosition() {
        return position;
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

    public UUID getDocumentId() {
        return documentId;
    }

    public boolean references(UUID documentIdToCheck) {
        return Arrays.asList(referencedDocuments.split(",")).contains(documentIdToCheck.toString());
    }

    public String getDefinition() {
        return definition;
    }

    public RuleExecutionEntity getExecution() {
        return execution;
    }

    public void setExecution(RuleExecutionEntity execution) {
        this.execution = execution;
    }
}
