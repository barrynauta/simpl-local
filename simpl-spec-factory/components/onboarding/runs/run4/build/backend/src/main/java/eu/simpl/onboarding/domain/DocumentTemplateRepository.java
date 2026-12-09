package eu.simpl.onboarding.domain;

public interface DocumentTemplateRepository extends org.springframework.data.jpa.repository.JpaRepository<DocumentTemplate, java.util.UUID> {
    java.util.List<DocumentTemplate> findByTemplateIdOrderByPosition(java.util.UUID templateId);
    boolean existsByMimeTypeId(java.util.UUID mimeTypeId);
    void deleteByTemplateId(java.util.UUID templateId);
}
