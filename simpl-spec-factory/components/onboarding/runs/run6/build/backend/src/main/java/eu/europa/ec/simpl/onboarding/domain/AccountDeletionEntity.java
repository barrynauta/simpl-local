package eu.europa.ec.simpl.onboarding.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** An applicant account marked for deletion by DELETE /tier1/v2/user (D13). */
@Entity
@Table(name = "account_deletion")
public class AccountDeletionEntity {
    @Id
    public String sub;

    public String username;

    public String realm;

    @Column(name = "requested_at", nullable = false)
    public Instant requestedAt;

    @Column(name = "last_attempt_at")
    public Instant lastAttemptAt;

    @Column(nullable = false)
    public int attempts;
}
