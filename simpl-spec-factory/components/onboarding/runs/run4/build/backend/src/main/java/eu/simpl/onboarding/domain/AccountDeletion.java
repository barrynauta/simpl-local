package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** An applicant account marked for deletion with DELETE /user (D13). */
@Entity
@Table(name = "account_deletion")
public class AccountDeletion {
    @Id
    @Column(name = "applicant_id")
    public String applicantId;
    @Column(name = "requested_at")
    public Instant requestedAt;
}
