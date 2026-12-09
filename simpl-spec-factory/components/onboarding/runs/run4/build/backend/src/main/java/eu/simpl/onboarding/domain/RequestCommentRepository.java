package eu.simpl.onboarding.domain;

public interface RequestCommentRepository extends org.springframework.data.jpa.repository.JpaRepository<RequestComment, java.util.UUID> {
    java.util.List<RequestComment> findByRequestIdOrderByCreatedAtDesc(java.util.UUID requestId);
    java.util.List<RequestComment> findByRequestIdIn(java.util.Collection<java.util.UUID> requestIds);
}
