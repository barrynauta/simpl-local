package eu.europa.ec.simpl.onboarding.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A plain text comment on a request (CDM OnboardingComment, D25, D77). */
@Entity
@Table(name = "request_comment")
public class CommentEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id")
    private OnboardingRequestEntity request;

    @Column(nullable = false)
    private String author;

    @Column(nullable = false, length = 5000)
    private String content;

    @Column(name = "creation_timestamp", nullable = false)
    private Instant creationTimestamp;

    @Column(name = "update_timestamp", nullable = false)
    private Instant updateTimestamp;

    protected CommentEntity() {}

    public CommentEntity(UUID id, OnboardingRequestEntity request, String author, String content, Instant now) {
        this.id = id;
        this.request = request;
        this.author = author;
        this.content = content;
        this.creationTimestamp = now;
        this.updateTimestamp = now;
    }

    public UUID getId() {
        return id;
    }

    public String getAuthor() {
        return author;
    }

    public String getContent() {
        return content;
    }

    public Instant getCreationTimestamp() {
        return creationTimestamp;
    }

    public Instant getUpdateTimestamp() {
        return updateTimestamp;
    }
}
