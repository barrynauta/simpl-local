package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Onboarding request (CDM OnboardingRequest) with the applicant snapshot (CDM ApplicantUser, D14). */
@Entity
@Table(name = "onboarding_request")
public class OnboardingRequest {
    @Id
    public UUID id;
    @Column(name = "applicant_id")
    public String applicantId;
    @Column(name = "applicant_username")
    public String applicantUsername;
    @Column(name = "applicant_first_name")
    public String applicantFirstName;
    @Column(name = "applicant_last_name")
    public String applicantLastName;
    @Column(name = "applicant_email")
    public String applicantEmail;
    @Column(name = "applicant_auth_provider")
    public String applicantAuthProvider;
    public String organization;
    @Column(name = "contact_email")
    public String contactEmail;
    @Column(name = "participant_type_id")
    public UUID participantTypeId;
    @Column(name = "template_id")
    public UUID templateId;
    @Column(name = "application_instructions")
    public String applicationInstructions;
    @Enumerated(EnumType.STRING)
    public RequestStatus status;
    @Column(name = "rejection_cause")
    public String rejectionCause;
    @Column(name = "expiration_timeframe")
    public long expirationTimeframe;
    @Enumerated(EnumType.STRING)
    @Column(name = "expiration_unit")
    public TimeUnitValue expirationUnit;
    @Column(name = "participant_id")
    public UUID participantId;
    @Column(name = "credential_id")
    public String credentialId;
    @ElementCollection
    @CollectionTable(name = "request_identity_attribute", joinColumns = @JoinColumn(name = "request_id"))
    @OrderColumn(name = "position")
    @Column(name = "code")
    public List<String> identityAttributes = new ArrayList<>();
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;
    @Column(name = "last_status_update_at")
    public Instant lastStatusUpdateAt;
    @Version
    public long version;
}
