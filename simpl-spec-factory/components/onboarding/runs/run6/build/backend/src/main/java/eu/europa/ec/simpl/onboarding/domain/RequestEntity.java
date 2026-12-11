package eu.europa.ec.simpl.onboarding.domain;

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

/** An onboarding request with its snapshot of the applicant, documents, comments and rules. */
@Entity
@Table(name = "onboarding_request")
public class RequestEntity {
    @Id
    public UUID id;

    @Version
    public long version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    public RequestStatus status;

    @Column(name = "participant_type_id", nullable = false)
    public UUID participantTypeId;

    @Column(name = "template_id", nullable = false)
    public UUID templateId;

    @Column(nullable = false)
    public String organization;

    @Column(name = "contact_email", nullable = false)
    public String contactEmail;

    @Column(name = "applicant_sub", nullable = false)
    public String applicantSub;

    @Column(name = "applicant_username")
    public String applicantUsername;

    @Column(name = "applicant_first_name")
    public String applicantFirstName;

    @Column(name = "applicant_last_name")
    public String applicantLastName;

    @Column(name = "applicant_email")
    public String applicantEmail;

    @Column(name = "applicant_realm")
    public String applicantRealm;

    @Column(name = "auth_provider", nullable = false)
    public String authProvider;

    @Column(name = "rejection_cause")
    public String rejectionCause;

    @Column(name = "expiration_timeframe", nullable = false)
    public long expirationTimeframe;

    @Enumerated(EnumType.STRING)
    @Column(name = "expiration_unit", nullable = false)
    public TimeUnit expirationUnit;

    @Column(name = "participant_id")
    public UUID participantId;

    @Column(name = "credential_id")
    public String credentialId;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    public Instant updatedAt;

    @Column(name = "last_status_update_at", nullable = false)
    public Instant lastStatusUpdateAt;

    @Column(name = "retention_attempt_at")
    public Instant retentionAttemptAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "request_id", nullable = false)
    @OrderBy("position")
    public List<RequestDocumentEntity> documents = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "request_id", nullable = false)
    @OrderBy("createdAt DESC")
    public List<CommentEntity> comments = new ArrayList<>();

    /** Top-level rules only; children have no request_id and hang off their parent. */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "request_id", nullable = false)
    @OrderBy("position")
    public List<RequestRuleEntity> rules = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "request_identity_attribute", joinColumns = @JoinColumn(name = "request_id"))
    @OrderColumn(name = "position")
    @Column(name = "code", nullable = false)
    public List<String> identityAttributes = new ArrayList<>();

    public RequestDocumentEntity document(UUID documentId) {
        return documents.stream()
                .filter(d -> d.id.equals(documentId))
                .findFirst()
                .orElse(null);
    }
}
