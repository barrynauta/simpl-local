package eu.europa.ec.simpl.onboarding.persistence;

import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.domain.TimeUnit;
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
import java.util.UUID;

/** An onboarding request (CDM OnboardingRequest), with the applicant snapshot of D14. */
@Entity
@Table(name = "onboarding_request")
public class OnboardingRequestEntity {

    @Id
    private UUID id;

    @Version
    private long version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;

    @Column(name = "applicant_id", nullable = false)
    private String applicantId;

    @Column(name = "applicant_username")
    private String applicantUsername;

    @Column(name = "applicant_first_name")
    private String applicantFirstName;

    @Column(name = "applicant_last_name")
    private String applicantLastName;

    @Column(name = "applicant_email")
    private String applicantEmail;

    @Column(name = "participant_type", nullable = false)
    private String participantType;

    @Column(name = "template_id", nullable = false)
    private UUID templateId;

    @Column(name = "application_instructions")
    private String applicationInstructions;

    @Column(nullable = false)
    private String organization;

    @Column(name = "contact_email", nullable = false)
    private String contactEmail;

    @Column(name = "rejection_cause")
    private String rejectionCause;

    @Column(name = "expiration_timeframe", nullable = false)
    private long expirationTimeframe;

    @Enumerated(EnumType.STRING)
    @Column(name = "expiration_timeframe_time_unit", nullable = false)
    private TimeUnit expirationTimeframeTimeUnit;

    @Column(name = "participant_id")
    private UUID participantId;

    @Column(name = "credential_id")
    private String credentialId;

    @Column(name = "creation_timestamp", nullable = false)
    private Instant creationTimestamp;

    @Column(name = "update_timestamp", nullable = false)
    private Instant updateTimestamp;

    @Column(name = "last_status_update_timestamp", nullable = false)
    private Instant lastStatusUpdateTimestamp;

    @ElementCollection
    @CollectionTable(name = "request_identity_attribute", joinColumns = @JoinColumn(name = "request_id"))
    @OrderColumn(name = "position")
    @Column(name = "code")
    private List<String> identityAttributes = new ArrayList<>();

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<RequestDocumentEntity> documents = new ArrayList<>();

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("creationTimestamp DESC")
    private List<CommentEntity> comments = new ArrayList<>();

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<RuleSnapshotEntity> ruleSnapshots = new ArrayList<>();

    protected OnboardingRequestEntity() {}

    public OnboardingRequestEntity(UUID id, Instant now) {
        this.id = id;
        this.status = RequestStatus.IN_PROGRESS;
        this.creationTimestamp = now;
        this.updateTimestamp = now;
        this.lastStatusUpdateTimestamp = now;
    }

    /** Moves the request to a new status and restarts the expiry clock (D7, D12). */
    public void changeStatus(RequestStatus newStatus, Instant now) {
        this.status = newStatus;
        this.lastStatusUpdateTimestamp = now;
        this.updateTimestamp = now;
    }

    public void touch(Instant now) {
        this.updateTimestamp = now;
    }

    public UUID getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public String getApplicantId() {
        return applicantId;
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

    public void setApplicant(String id, String username, String firstName, String lastName, String email) {
        this.applicantId = id;
        this.applicantUsername = username;
        this.applicantFirstName = firstName;
        this.applicantLastName = lastName;
        this.applicantEmail = email;
    }

    public String getParticipantType() {
        return participantType;
    }

    public void setParticipantType(String participantType) {
        this.participantType = participantType;
    }

    public UUID getTemplateId() {
        return templateId;
    }

    public void setTemplateId(UUID templateId) {
        this.templateId = templateId;
    }

    public String getApplicationInstructions() {
        return applicationInstructions;
    }

    public void setApplicationInstructions(String applicationInstructions) {
        this.applicationInstructions = applicationInstructions;
    }

    public String getOrganization() {
        return organization;
    }

    public void setOrganization(String organization) {
        this.organization = organization;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getRejectionCause() {
        return rejectionCause;
    }

    public void setRejectionCause(String rejectionCause) {
        this.rejectionCause = rejectionCause;
    }

    public long getExpirationTimeframe() {
        return expirationTimeframe;
    }

    public void setExpirationTimeframe(long expirationTimeframe) {
        this.expirationTimeframe = expirationTimeframe;
    }

    public TimeUnit getExpirationTimeframeTimeUnit() {
        return expirationTimeframeTimeUnit;
    }

    public void setExpirationTimeframeTimeUnit(TimeUnit unit) {
        this.expirationTimeframeTimeUnit = unit;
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

    public Instant getCreationTimestamp() {
        return creationTimestamp;
    }

    public Instant getUpdateTimestamp() {
        return updateTimestamp;
    }

    public Instant getLastStatusUpdateTimestamp() {
        return lastStatusUpdateTimestamp;
    }

    public List<String> getIdentityAttributes() {
        return identityAttributes;
    }

    public void replaceIdentityAttributes(List<String> codes) {
        identityAttributes.clear();
        identityAttributes.addAll(codes);
    }

    public List<RequestDocumentEntity> getDocuments() {
        return documents;
    }

    public List<CommentEntity> getComments() {
        return comments;
    }

    public List<RuleSnapshotEntity> getRuleSnapshots() {
        return ruleSnapshots;
    }
}
