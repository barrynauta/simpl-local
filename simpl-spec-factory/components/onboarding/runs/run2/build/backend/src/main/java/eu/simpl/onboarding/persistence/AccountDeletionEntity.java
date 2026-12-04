package eu.simpl.onboarding.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

/** Persistence of AccountDeletion (see docs/architecture.md for the CDM trace). */
@Entity
@Table(name = "account_deletion")
public class AccountDeletionEntity {

    @Id
    @Column(name = "user_sub")
    private String userSub;

    @Column(name = "requested_at")
    private Instant requestedAt;


    public String getUserSub() {
        return userSub;
    }

    public void setUserSub(String userSub) {
        this.userSub = userSub;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(Instant requestedAt) {
        this.requestedAt = requestedAt;
    }
}
