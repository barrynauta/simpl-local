package eu.simpl.onboarding.persistence;

import eu.simpl.onboarding.domain.AuthProvider;
import eu.simpl.onboarding.domain.ExpirationTimeUnit;
import eu.simpl.onboarding.domain.OnboardingStatus;
import eu.simpl.onboarding.domain.ParticipantType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Onboarding request, the aggregate root of its documents, comments, identity attributes and rule executions (CDM
 * OnboardingRequest, rule DDD-11). The applicant fields are a snapshot of the Keycloak user taken at creation (D14).
 */
@Entity
@Table(name = "onboarding_request")
public class RequestEntity {

    @Id
    private UUID id;

    @Column(name = "owner_sub", nullable = false)
    private String ownerSub;

    @Column(name = "applicant_username")
    private String applicantUsername;

    @Column(name = "applicant_first_name")
    private String applicantFirstName;

    @Column(name = "applicant_last_name")
    private String applicantLastName;

    @Column(name = "applicant_email")
    private String applicantEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "auth_provider", nullable = false)
    private AuthProvider authProvider;

    @Column(nullable = false)
    private String organization;

    @Column(name = "organization_key", nullable = false)
    private String organizationKey;

    @Column(name = "contact_email", nullable = false)
    private String contactEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "participant_type", nullable = false)
    private ParticipantType participantType;

    @Column(name = "template_id")
    private UUID templateId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OnboardingStatus status;

    @Column(name = "rejection_cause")
    private String rejectionCause;

    @Column(name = "expiration_timeframe", nullable = false)
    private int expirationTimeframe;

    @Enumerated(EnumType.STRING)
    @Column(name = "expiration_unit", nullable = false)
    private ExpirationTimeUnit expirationUnit;

    @Column(name = "participant_id")
    private UUID participantId;

    @Column(name = "credential_id")
    private String credentialId;

    @Column(name = "submit_count", nullable = false)
    private int submitCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "last_status_update_at", nullable = false)
    private Instant lastStatusUpdateAt;

    @Column(name = "evaluation_started_at")
    private Instant evaluationStartedAt;

    @Version
    private long version;

    @ElementCollection
    @CollectionTable(name = "request_identity_attribute", joinColumns = @JoinColumn(name = "request_id"))
    @OrderColumn(name = "position")
    @Column(name = "code", nullable = false)
    private List<String> identityAttributes = new ArrayList<>();

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<DocumentEntity> documents = new ArrayList<>();

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt DESC")
    private List<CommentEntity> comments = new ArrayList<>();

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<RuleExecutionEntity> executions = new ArrayList<>();

    protected RequestEntity() {}

    public RequestEntity(UUID id, String ownerSub, Instant now) {
        this.id = id;
        this.ownerSub = ownerSub;
        this.status = OnboardingStatus.IN_PROGRESS;
        this.createdAt = now;
        this.updatedAt = now;
        this.lastStatusUpdateAt = now;
    }

    public static String organizationKey(String organization) {
        return organization.trim().toLowerCase(Locale.ROOT);
    }

    /** Applies a status change and restarts the expiry clock (decision D7, D12). */
    public void changeStatus(OnboardingStatus newStatus, Instant now) {
        this.status = newStatus;
        this.lastStatusUpdateAt = now;
        this.updatedAt = now;
        this.evaluationStartedAt = newStatus == OnboardingStatus.EVALUATING ? now : null;
    }

    public void touch(Instant now) {
        this.updatedAt = now;
    }

    public void setApplicant(String username, String firstName, String lastName, String email, AuthProvider provider) {
        this.applicantUsername = username;
        this.applicantFirstName = firstName;
        this.applicantLastName = lastName;
        this.applicantEmail = email;
        this.authProvider = provider;
    }

    public void setOrganization(String organization) {
        this.organization = organization;
        this.organizationKey = organizationKey(organization);
    }

    public UUID getId() {
        return id;
    }

    public String getOwnerSub() {
        return ownerSub;
    }

    public String getApplicantUsername() {
        return applicantUsername;
    }

    public String getApplicantFirstName() {
        return applicantFirstName;
    }

    public String getApplicantLastName() {
        return applicantLastName;
    }

    public String getApplicantEmail() {
        return applicantEmail;
    }

    public AuthProvider getAuthProvider() {
        return authProvider;
    }

    public String getOrganization() {
        return organization;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public ParticipantType getParticipantType() {
        return participantType;
    }

    public void setParticipantType(ParticipantType participantType) {
        this.participantType = participantType;
    }

    public UUID getTemplateId() {
        return templateId;
    }

    public void setTemplateId(UUID templateId) {
        this.templateId = templateId;
    }

    public OnboardingStatus getStatus() {
        return status;
    }

    public String getRejectionCause() {
        return rejectionCause;
    }

    public void setRejectionCause(String rejectionCause) {
        this.rejectionCause = rejectionCause;
    }

    public int getExpirationTimeframe() {
        return expirationTimeframe;
    }

    public void setExpirationTimeframe(int expirationTimeframe) {
        this.expirationTimeframe = expirationTimeframe;
    }

    public ExpirationTimeUnit getExpirationUnit() {
        return expirationUnit;
    }

    public void setExpirationUnit(ExpirationTimeUnit expirationUnit) {
        this.expirationUnit = expirationUnit;
    }

    public UUID getParticipantId() {
        return participantId;
    }

    public void setParticipantId(UUID participantId) {
        this.participantId = participantId;
    }

    public String getCredentialId() {
        return credentialId;
    }

    public void setCredentialId(String credentialId) {
        this.credentialId = credentialId;
    }

    public int getSubmitCount() {
        return submitCount;
    }

    public void countSubmit() {
        this.submitCount++;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getLastStatusUpdateAt() {
        return lastStatusUpdateAt;
    }

    public Instant getEvaluationStartedAt() {
        return evaluationStartedAt;
    }

    public long getVersion() {
        return version;
    }

    public List<String> getIdentityAttributes() {
        return identityAttributes;
    }

    public void replaceIdentityAttributes(List<String> codes) {
        identityAttributes.clear();
        identityAttributes.addAll(codes);
    }

    public List<DocumentEntity> getDocuments() {
        return documents;
    }

    public List<CommentEntity> getComments() {
        return comments;
    }

    public List<RuleExecutionEntity> getExecutions() {
        return executions;
    }
}
