package eu.europa.ec.simpl.onboarding.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** An applicant account marked for deletion by DELETE /user (D13); the account deletion job handles it. */
@Entity
@Table(name = "account_deletion")
public class AccountDeletionEntity {

    @Id
    @Column(name = "applicant_id")
    private String applicantId;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    private String username;

    protected AccountDeletionEntity() {}

    public AccountDeletionEntity(String applicantId, String username, Instant requestedAt) {
        this.applicantId = applicantId;
        this.username = username;
        this.requestedAt = requestedAt;
    }

    public String getApplicantId() {
        return applicantId;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public String getUsername() {
        return username;
    }
}
