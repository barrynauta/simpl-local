package eu.simpl.onboarding.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Plain text comment (CDM OnboardingComment, D25); author = preferred_username (D77). */
@Entity
@Table(name = "request_comment")
public class RequestComment {
    @Id
    public UUID id;
    @Column(name = "request_id")
    public UUID requestId;
    public String author;
    public String content;
    @Column(name = "created_at")
    public Instant createdAt;
    @Column(name = "updated_at")
    public Instant updatedAt;
}
