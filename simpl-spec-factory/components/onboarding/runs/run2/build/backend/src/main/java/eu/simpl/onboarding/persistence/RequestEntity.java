package eu.simpl.onboarding.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

/** Persistence of Request (see docs/architecture.md for the CDM trace). */
@Entity
@Table(name = "onboarding_request")
public class RequestEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "owner_sub")
    private String ownerSub;

    @Column(name = "applicant_username")
    private String applicantUsername;

    @Column(name = "applicant_first_name")
    private String applicantFirstName;

    @Column(name = "applicant_last_name")
    private String applicantLastName;

    @Column(name = "applicant_email")
    private String applicantEmail;

    @Column(name = "auth_provider")
    private String authProvider;

    @Column(name = "participant_type")
    private String participantType;

    @Column(name = "template_id")
    private UUID templateId;

    @Column(name = "organization")
    private String organization;

    @Column(name = "organization_key")
    private String organizationKey;

    @Column(name = "contact_email")
    private String contactEmail;

    @Column(name = "status")
    private String status;

    @Column(name = "rejection_cause")
    private String rejectionCause;

    @Column(name = "expiration_timeframe")
    private int expirationTimeframe;

    @Column(name = "expiration_unit")
    private String expirationUnit;

    @Column(name = "participant_id")
    private UUID participantId;

    @Column(name = "credential_id")
    private String credentialId;

    @Column(name = "submit_count")
    private int submitCount;

    @Column(name = "evaluation_started_at")
    private Instant evaluationStartedAt;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "last_status_update_at")
    private Instant lastStatusUpdateAt;

    @Version
    @Column(name = "version")
    private long version;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "request_identity_attribute", joinColumns = @JoinColumn(name = "request_id"))
    @OrderColumn(name = "position")
    @Column(name = "code")
    private List<String> identityAttributes = new ArrayList<>();

    public List<String> getIdentityAttributes() {
        return identityAttributes;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getOwnerSub() {
        return ownerSub;
    }

    public void setOwnerSub(String ownerSub) {
        this.ownerSub = ownerSub;
    }

    public String getApplicantUsername() {
        return applicantUsername;
    }

    public void setApplicantUsername(String applicantUsername) {
        this.applicantUsername = applicantUsername;
    }

    public String getApplicantFirstName() {
        return applicantFirstName;
    }

    public void setApplicantFirstName(String applicantFirstName) {
        this.applicantFirstName = applicantFirstName;
    }

    public String getApplicantLastName() {
        return applicantLastName;
    }

    public void setApplicantLastName(String applicantLastName) {
        this.applicantLastName = applicantLastName;
    }

    public String getApplicantEmail() {
        return applicantEmail;
    }

    public void setApplicantEmail(String applicantEmail) {
        this.applicantEmail = applicantEmail;
    }

    public String getAuthProvider() {
        return authProvider;
    }

    public void setAuthProvider(String authProvider) {
        this.authProvider = authProvider;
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

    public String getOrganization() {
        return organization;
    }

    public void setOrganization(String organization) {
        this.organization = organization;
    }

    public String getOrganizationKey() {
        return organizationKey;
    }

    public void setOrganizationKey(String organizationKey) {
        this.organizationKey = organizationKey;
    }

    public String getContactEmail() {
        return contactEmail;
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public String getExpirationUnit() {
        return expirationUnit;
    }

    public void setExpirationUnit(String expirationUnit) {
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

    public void setSubmitCount(int submitCount) {
        this.submitCount = submitCount;
    }

    public Instant getEvaluationStartedAt() {
        return evaluationStartedAt;
    }

    public void setEvaluationStartedAt(Instant evaluationStartedAt) {
        this.evaluationStartedAt = evaluationStartedAt;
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

    public Instant getLastStatusUpdateAt() {
        return lastStatusUpdateAt;
    }

    public void setLastStatusUpdateAt(Instant lastStatusUpdateAt) {
        this.lastStatusUpdateAt = lastStatusUpdateAt;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }
}
