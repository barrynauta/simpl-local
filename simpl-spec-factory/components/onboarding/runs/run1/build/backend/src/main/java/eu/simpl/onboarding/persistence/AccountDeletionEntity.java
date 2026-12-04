package eu.simpl.onboarding.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** An applicant account marked for deletion by DELETE /user, handled by the account deletion job (decision D13). */
@Entity
@Table(name = "account_deletion")
public class AccountDeletionEntity {

    @Id
    private String sub;

    private String username;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    protected AccountDeletionEntity() {}

    public AccountDeletionEntity(String sub, String username, Instant requestedAt) {
        this.sub = sub;
        this.username = username;
        this.requestedAt = requestedAt;
    }

    public String getSub() {
        return sub;
    }

    public String getUsername() {
        return username;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }
}
