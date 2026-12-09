package eu.simpl.onboarding.domain;

public interface RequestDocumentRepository extends org.springframework.data.jpa.repository.JpaRepository<RequestDocument, java.util.UUID> {
    java.util.List<RequestDocument> findByRequestIdOrderByPosition(java.util.UUID requestId);
    java.util.List<RequestDocument> findByRequestIdIn(java.util.Collection<java.util.UUID> requestIds);
    boolean existsByMimeTypeId(java.util.UUID mimeTypeId);
}
